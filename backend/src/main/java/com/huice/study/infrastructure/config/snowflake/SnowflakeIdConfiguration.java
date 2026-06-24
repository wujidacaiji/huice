package com.huice.study.infrastructure.config.snowflake;

import com.huice.study.support.core.IdGenerator;
import org.redisson.api.RLock;
import org.redisson.api.RMap;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.apache.commons.lang3.StringUtils;
import lombok.extern.slf4j.Slf4j;
import com.huice.study.support.utils.thread.ThreadFactoryUtil;

/**
 * 雪花算法 Worker ID 分配配置，在分布式环境中自动分配和心跳续约。
 */
@Slf4j // 自动生成 log 字段（private static final Logger log）
@Configuration
@Lazy(false)
public class SnowflakeIdConfiguration implements InitializingBean {

    // ScheduledExecutorService：Java 并发库中的定时任务框架。
    // newScheduledThreadPool(1)：创建单线程的定时调度池，核心线程数 = 1。
    // 比 java.util.Timer 更先进：Timer 是单线程，一个任务抛异常会杀死所有任务。
    // ScheduledThreadPoolExecutor 用线程池管理，任务异常不会影响其他任务。
    // 参考：https://docs.oracle.com/javase/8/docs/api/java/util/concurrent/ScheduledThreadPoolExecutor.html
    private final ScheduledExecutorService scheduledExecutor = new ScheduledThreadPoolExecutor(1,
            ThreadFactoryUtil.build("snow-upload"));

    // @Value：Spring 的属性注入注解，从配置文件（application.yml/properties）读取值
    // "${snowflake.key:study-backend}"：读取 snowflake.key 属性，冒号后面是默认值
    // 如果配置文件中没有 snowflake.key，则使用默认值 "study-backend"
    // 参考：https://docs.spring.io/spring-framework/reference/core/beans/annotation-config/value-annotations.html
    @Value("${snowflake.key:study-backend}")
    private String snowflakeWorkerKey;

    private final static String ID_LOCK_KEY_PREFIX = "snowflake.lock:";
    private final static String ID_WORK_ID_KEY_PREFIX = "snowflake.workers:";
    // MAX_WORK_ID = 1020：最多 1020 个 Worker（雪花算法 10 位最多 1024，预留 4 个）
    private final static int MAX_WORK_ID = 1020;
    // MAX_INTERVAL = 10 分钟：超过 10 分钟没有心跳上报，Worker ID 被视为过期可回收
    private final static long MAX_INTERVAL = 10 * 60 * 1000;

    private long currentWorkerId = -1L;

    @Resource
    // @Qualifier("global")：指定要注入的 Bean 名称，当有多个相同类型的 Bean 时用来区分
    // RedissonClient：Redis 的 Java 客户端，提供分布式锁（RLock）、分布式 Map（RMap）等
    // 参考：https://github.com/redisson/redisson/wiki/
    @Qualifier("global")
    private RedissonClient redissonClient;

    // 实例初始化块（Instance Initializer Block）：在构造函数之前执行，每个实例创建时调用一次
    // InetAddress.getLocalHost().getHostAddress()：获取本机 IP 地址
    // 用 IP 地址作为机器的唯一标识，用于关联 Worker ID
    // 参考：https://docs.oracle.com/javase/8/docs/api/java/net/InetAddress.html
    private final String localIp;
    {
        try {
            localIp = InetAddress.getLocalHost().getHostAddress();
        } catch (UnknownHostException e) {
            throw new RuntimeException(e);
        }
    }

    private RLock getLock() {
        return redissonClient.getLock(ID_LOCK_KEY_PREFIX + snowflakeWorkerKey);
    }

    private RMap<String, String> getMap() {
        String key = ID_WORK_ID_KEY_PREFIX + snowflakeWorkerKey;
        return redissonClient.getMap(key);
    }

    // @PostConstruct：javax.annotation 注解，标记在依赖注入完成后执行的方法
    // Spring Bean 生命周期：构造方法 → @Autowired/@Resource 注入 → @PostConstruct → 初始化完毕
    // 参考：https://docs.oracle.com/javaee/7/api/javax/annotation/PostConstruct.html
    @PostConstruct
    public void startup() {
        long workerId;

        // RLock：Redisson 的分布式锁实现，底层基于 Redis SET NX + Lua 脚本
        // 原理：tryLock(waitTime, leaseTime, unit) 用 Redis SET key value NX PX 30000 实现
        //   - waitTime=60：最多等 60 秒去获取锁
        //   - leaseTime=600：获取到锁后最多持有 600 秒，到期自动释放（防止死锁）
        //   - 如果获取失败（其他线程持有锁），当前线程会阻塞等待
        // 分布式锁解决什么问题？多个服务实例并发分配 Worker ID，需保证同一时刻只有一个实例修改
        // 参考 Redisson 分布式锁：https://github.com/redisson/redisson/wiki/8.-Distributed-locks-and-synchronizers
        RLock lock = this.getLock();
        try {
            log.info("IdGenerator->idWorker->开始获取分布式锁【svc:{}】", snowflakeWorkerKey);
            if (lock.tryLock(60, 600, TimeUnit.SECONDS)) {
                try {
                    workerId = generateWorkerId();
                } finally {
                    lock.unlock();
                }
            } else {
                throw new RuntimeException(String.format("idWorker获取分布式锁失败【svc:%s】", snowflakeWorkerKey));
            }
        } catch (Exception ex) {
            log.error("获取分布式ID异常", ex);
            throw new RuntimeException(String.format("idWorker创建workerId异常【svc:%s】", snowflakeWorkerKey));
        }

        this.currentWorkerId = workerId;

        SnowflakeIdWorker worker = new SnowflakeIdWorker(workerId);
        IdGenerator.register(worker::nextId);
    }

    // 生成或复用 Worker ID
    // 流程：查 Redis 中本机 IP 有无记录 → 有则复用 / 无则分配新的
    private long generateWorkerId() {
        // RMap：Redisson 的分布式 Map 实现，底层对应 Redis 的 Hash 数据结构
        // readAllMap()：读取整个 Hash 的所有字段和值
        // Map<String, String>：Java 集合框架中的键值对接口
        // 参考：https://docs.oracle.com/javase/8/docs/api/java/util/Map.html
        RMap<String, String> rMap = this.getMap();
        Map<String, String> historyMap = rMap.readAllMap();

        // 以本机 IP 为 Key 查询 Redis 中是否有已分配的 Worker ID
        String workerIdAndTimestamp = historyMap.get(localIp);

        long workerId;
        if (StringUtils.isNotEmpty(workerIdAndTimestamp)) {
            // 格式：workerId&timestamp，用 & 分割
            // StringUtils.split()：commons-lang3 的工具方法，支持 null 安全
            // Long.parseLong()：字符串→long 的解析，可能抛 NumberFormatException
            String[] value = StringUtils.split(workerIdAndTimestamp, '&');
            workerId = Long.parseLong(value[0]);
            log.info("复用workerId【localIp:{}, workerId:{}】", localIp, workerId);
        } else {
            workerId = allocateWorkerId(historyMap, localIp);
        }
        // 将本机 IP 和 Worker ID 写入 Redis（即心跳上报的体现）
        save(rMap, localIp, workerId);

        return workerId;
    }

    private void save(RMap<String, String> map, String localIp, Long workerId) {
        map.put(localIp, workerId + "&" + System.currentTimeMillis());
    }

    // 分配新的 Worker ID
    // 算法：遍历 0~1019，找第一个"未被占用"或"已过期（10 分钟无心跳）"的 ID
    private long allocateWorkerId(Map<String, String> historyMap, String localIp) {
        // 数组初始化：new int[MAX_WORK_ID] 默认值全为 0
        // arr[workerId] = 1 表示该 ID 被占用
        int[] arr = new int[MAX_WORK_ID];
        long[] timestamp = new long[MAX_WORK_ID];
        // Map.values() 返回所有值的 Collection 视图
        // forEach()：Java 8 Iterable 接口的默认方法，接收 Consumer 函数式接口
        // Lambda：v -> { ... } 等同于匿名内部类 new Consumer<String>() { void accept(String v) { ... } }
        // 参考：https://docs.oracle.com/javase/tutorial/java/javaOO/lambdaexpressions.html
        historyMap.values().forEach(v -> {
            String[] value = StringUtils.split(v, '&');
            int workerId = Integer.parseInt(value[0]);
            if(workerId >= MAX_WORK_ID) {
                log.error("localIp: {} wrong workerId: {}", localIp, workerId);
                return;
            }
            arr[workerId] = 1;
            timestamp[workerId] = Long.parseLong(value[1]);
        });

        // System.currentTimeMillis()：返回当前时间的毫秒时间戳（从 1970-01-01 UTC 开始）
        // 参考：https://docs.oracle.com/javase/8/docs/api/java/lang/System.html#currentTimeMillis--
        long now = System.currentTimeMillis();
        // 遍历 0 ~ MAX_WORK_ID-1，找空闲或过期的 Worker ID
        for (int m = 0; m < MAX_WORK_ID; m++) {
            // arr[m] == 0：未被占用 ← 直接复用
            // now - timestamp[m] > MAX_INTERVAL：超过 10 分钟没有心跳 ← 认为该机器已宕机，回收 ID
            if (arr[m] == 0 || now - timestamp[m] > MAX_INTERVAL) {
                log.info("IdGenerator->获取workerId成功【localIp:{}, workerId:{}】", localIp, m);
                return m;
            }
        }

        log.error("workerId已满【localIp:{}】", localIp);
        throw new RuntimeException("workerId已满 localIp:" + localIp);
    }

    // afterPropertiesSet()：InitializingBean 接口的方法，所有属性注入完成后执行
    // Spring 生命周期回调的三种方式：
    //   1. @PostConstruct 注解
    //   2. InitializingBean.afterPropertiesSet()
    //   3. @Bean(initMethod = "customInit")
    // 执行顺序：构造方法 → @PostConstruct → afterPropertiesSet() → 自定义 init-method
    // 参考：https://docs.spring.io/spring-framework/reference/core/beans/annotation-config/postconstruct.html
    @Override
    public void afterPropertiesSet() {
        // scheduleWithFixedDelay(command, initialDelay, delay, unit)：
        //   延迟 1 分钟后首次执行，之后每次执行完等 1 分钟再执行下次
        //   与 scheduleAtFixedRate 区别：FixedDelay 严格等待上次任务完成，不重叠执行
        //   参考：https://docs.oracle.com/javase/8/docs/api/java/util/concurrent/ScheduledExecutorService.html
        scheduledExecutor.scheduleWithFixedDelay(() -> {
            RMap<String, String> map = this.getMap();
            heart(map);
            RLock lock = this.getLock();
            try {
                if (lock.tryLock(1, 10, TimeUnit.SECONDS)) {
                    try {
                        removeWorkerId(map);
                    } finally {
                        lock.unlock();
                    }
                }
            } catch (InterruptedException ignored) {
            }
        }, 1, 1, TimeUnit.MINUTES);
    }

    private void heart(RMap<String, String> map) {
        try {
            if (this.currentWorkerId >= 0) {
                save(map, localIp, currentWorkerId);
            } else {
                log.error("workerId未生成成功，定时上报未生效【localIp:{}, workerId:{}】", localIp, this.currentWorkerId);
            }
        } catch (Exception ex) {
            log.error("异常", ex);
        }
    }

    private void removeWorkerId(RMap<String, String> map) {
        try {
            Map<String, String> memMap = map.readAllMap();
            for (Map.Entry<String, String> item : memMap.entrySet()) {
                String workerIdTimestamp = item.getValue();
                if (null != workerIdTimestamp) {
                    long timeStamp = Long.parseLong(workerIdTimestamp.split("&")[1]);
                    if (System.currentTimeMillis() - timeStamp > MAX_INTERVAL) {
                        log.info("删除过期workerId【localIp:{}, workerId:{}】", item.getKey(), item.getValue());
                        map.remove(item.getKey());
                    }
                }
            }
        } catch (Exception ex) {
            log.error("removeWorkerId->异常", ex);
        }
    }
}