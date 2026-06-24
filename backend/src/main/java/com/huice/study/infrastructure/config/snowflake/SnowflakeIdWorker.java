package com.huice.study.infrastructure.config.snowflake;

import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.atomic.AtomicLong;

/**
 * 雪花算法（Snowflake）ID 生成器，生成 64 位分布式唯一 ID。
 */
@Slf4j // 自动生成 log 字段（private static final Logger log）
// 雪花算法 64 位 ID 布局（从左到右，高位到低位）：
//
//   0 | 0000000000 0000000000 000 | 0000000000 | 000000000000
//   ↑         ↑                      ↑            ↑
//  符号位     时间戳（41位）         工作机器ID    序列号（12位）
//  （始终为0）  从偏移时间起算的毫秒数    （10位）    同一毫秒内的递增序号
//
//   偏移时间（TIMESTAMP_OFFSET）= 2005-01-01 00:00:00 UTC ≈ 1,104,508,800,000 ms
//   41 位时间戳 ≈ 69 年，从 2005 年可用到 2074 年
//   10 位 Worker ID = 最多 1024 个节点
//   12 位序列号 = 每毫秒每节点最多 4096 个 ID
//
// 最终 ID 计算公式：(timestamp << 22) | (workerId << 12) | sequence
//           即：时间戳左移 22 位（10+12），WorkerID 左移 12 位，序列号占最低 12 位
// 参考 Twitter Snowflake 论文：https://github.com/twitter-archive/snowflake
public class SnowflakeIdWorker {

    // 位宽常量：每个段占多少 bit
    private final static long WORKER_ID_BITS = 10L;   // 机器 ID 占 10 位
    private final static long SEQUENCE_BITS = 12L;    // 序列号占 12 位

    // 时间偏移量（2005-01-01 00:00:00 UTC）：让时间戳从非零值开始，可用更久
    private final static long TIMESTAMP_OFFSET = 1104508800000L;
    // 位掩码计算：~(-1L << N) 生成长度为 N 位的全 1 掩码
    // 例：~(-1L << 10) = ~(0xFFFFFFFFFFFFFFC0) = 0x3FF = 1023
    // 这比直接写 1023 更好：清晰地表达了"这是 10 位能表示的最大值"
    // 参考：https://www.baeldung.com/java-bitwise-operators
    public final static long MAX_WORKER_ID = ~(-1L << WORKER_ID_BITS);
    public final static long MAX_SEQUENCE = ~(-1L << SEQUENCE_BITS);

    private final long workerId;

    // AtomicLong：Java 并发包（java.util.concurrent.atomic）提供的线程安全 Long
    // 用 CAS（Compare-And-Swap）实现原子操作，比 synchronized 锁性能更好
    // 底层依赖 Unsafe.compareAndSwapLong() 和 CPU 的 CMPXCHG 指令
    // 参考：https://docs.oracle.com/javase/8/docs/api/java/util/concurrent/atomic/AtomicLong.html
    private final AtomicLong atomicLastId = new AtomicLong();

    public SnowflakeIdWorker(long workerId) {
        // 参数校验：Worker ID 必须在 0 ~ MAX_WORKER_ID 之间
        // 防御式编程：尽早检查参数合法性，失败时尽快抛出异常（Fail-fast）
        if (workerId > MAX_WORKER_ID || workerId < 0) {
            log.error(String.format("SnowflakeIdWorker->worker Id can't be greater than %d or less than 0", MAX_WORKER_ID));
            throw new IllegalArgumentException(String.format("worker Id can't be greater than %d or less than 0", MAX_WORKER_ID));
        }
        this.workerId = workerId;
    }

    // 公开的 ID 生成入口，最多重试 256 次
    // 为什么需要重试？CAS 失败（其他线程先更新了 lastId）时需要重新尝试
    public long nextId() {
        for(int i=0; i<256; i++) {
            long id = internalNextId();
            if(id >= 0) {
                return id;
            }
        }
        // 256 次重试都失败（高并发下），抛出异常防止死循环
        throw new RuntimeException("Generate SnowflakeId Failed");
    }

    // 核心生成逻辑（内部方法，用 CAS 保证线程安全）
    private long internalNextId() {
        // step 1：读取上一次生成的 ID，从中提取时间戳
        // atomicLastId.get()：获取 AtomicLong 当前值（内存屏障保证可见性）
        // lastId >> SEQUENCE_BITS：右移 12 位，取高位（时间戳部分）
        // >> 是有符号右移（高位补符号位），>>> 是无符号右移（高位补 0）
        // 因为雪花 ID 最高位是 0（正数），所以 >> 和 >>> 结果一样
        // 参考：https://docs.oracle.com/javase/tutorial/java/nutsandbolts/op3.html
        long lastId = atomicLastId.get();
        long lastTimestamp = lastId >> SEQUENCE_BITS;

        // step 2：获取当前时间（毫秒，从偏移时间起算）
        long timestamp = timeGen();

        // step 3：根据时间戳和上一次 ID 计算新的 ID（不含 Worker ID 部分）
        long currentId;
        if(timestamp > lastTimestamp) {
            // 场景 A：当前时间 > 上次时间 → 新的一毫秒，序列号从 0 开始
            // timestamp << SEQUENCE_BITS：时间戳左移 12 位，低 12 位留空给序列号
            // 为什么要左移？因为最终 ID 布局是：时间戳(22位) + WorkerID(10位) + 序列号(12位)
            // 这里 currentId 暂存的是"时间戳 + 序列号"，低位 12 位就是序列号
            currentId = timestamp << SEQUENCE_BITS;
        }
        else if (timestamp == lastTimestamp) {
            // 场景 B：同一毫秒内 → 序列号递增
            if((lastId & MAX_SEQUENCE) == MAX_SEQUENCE) {
                // B1：序列号已满（4095）→ 等待下一毫秒
                // & 是按位与运算：lastId & MAX_SEQUENCE 取出低 12 位（序列号）
                // 参考：https://www.baeldung.com/java-bitwise-operators
                timestamp = tilNextMillis(lastTimestamp);
                currentId = timestamp << SEQUENCE_BITS;
            } else {
                // B2：序列号未满 → 直接自增 +1
                currentId = lastId + 1;
            }
        }
        else {
            // 场景 C：时钟回拨（当前时间 < 上次时间）
            // 时钟回拨导致可能生成重复 ID，是不允许的
            if(lastTimestamp - timestamp > 50) {
                // 回拨超过 50 毫秒 → 严重时钟异常，拒绝生成
                throw new RuntimeException(
                        String.format("SnowflakeIdWorker->Clock moved backwards.  Refusing to generate id for %d milliseconds", lastTimestamp - timestamp));
            }
            // 回拨不超过 50 毫秒 → 自旋等待，追回时间
            timestamp = tilNextMillis(lastTimestamp);
            currentId = timestamp << SEQUENCE_BITS;
        }

        // step 4：CAS（Compare-And-Swap）原子更新 lastId
        // compareAndSet(expected, newValue)：
        //   如果 atomicLastId 当前值是 lastId（没有被其他线程修改），则更新为 currentId，返回 true
        //   否则说明其他线程已经修改了，返回 false，需要重试
        // CAS 是无锁编程的核心机制，比 synchronized 更轻量
        // 参考：https://docs.oracle.com/javase/tutorial/essential/concurrency/atomicvars.html
        if(atomicLastId.compareAndSet(lastId, currentId)) {
            // CAS 成功：构造最终完整的 64 位 ID
            // currentId << WORKER_ID_BITS：将"时间戳+序列号"左移 10 位
            // | workerId：按位或运算，将 Worker ID 填入中间 10 位
            // 最终 ID 结构：| 时间戳(41位) | WorkerID(10位) | 序列号(12位) |
            return (currentId << WORKER_ID_BITS) | workerId;
        }

        // CAS 失败（其他线程抢先更新了），返回 -1 让外层重试
        return -1L;
    }

    // 自旋等待到下一毫秒
    private long tilNextMillis(long lastTimestamp) {
        long timestamp = timeGen();
        while (timestamp <= lastTimestamp) {
            // 忙等待（Busy Wait）：不断循环直到时间推进
            // 这里不调用 Thread.sleep() 是因为等 1ms 以内的超短间隔
            // Busy Wait 会一直占用 CPU，但只等几十微秒到 1 毫秒，比线程切换开销小
            timestamp = timeGen();
        }
        return timestamp;
    }

    // 获取相对时间戳（当前时间 - 偏移时间），单位毫秒
    private long timeGen() {
        return System.currentTimeMillis() - TIMESTAMP_OFFSET;
    }
}