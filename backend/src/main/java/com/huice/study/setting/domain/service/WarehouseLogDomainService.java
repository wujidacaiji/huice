package com.huice.study.setting.domain.service;

import com.huice.study.setting.domain.model.entity.WarehouseLog;
import com.huice.study.setting.domain.repository.IWarehouseLogRepository;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 仓库日志领域服务，封装日志记录的业务逻辑。
 */
@Service // ★ @Service — 告诉 Spring：这是"服务层"类，请管理它的生命周期。
         // Spring 启动时，用"组件扫描"（@ComponentScan）找到 @Service、@Component、@Repository 等注解，
         // 自动创建实例（称为 Bean），放入 IoC 容器（一个 Map）。
         // 其他类用 @Resource / @Autowired 就能获取到这个实例。
         // 这就是"控制反转"——创建对象的控制权从"开发者自己 new"反转给了"Spring 容器"。
public class WarehouseLogDomainService {

    @Resource // ★ @Resource — 依赖注入。Spring 从 IoC 容器中找到 IWarehouseLogRepository 的
              // 实现类实例（例如 WarehouseLogRepositoryImpl），自动赋值给这个字段。
              // 【不用 new】的好处：解耦。如果将来替换实现类，只需要改一行配置，不用改这里。
              // 参考（IoC/DI 原理）：https://www.baeldung.com/inversion-control-and-dependency-injection-in-spring
    private IWarehouseLogRepository warehouseLogRepository;

    /**
     * 按仓库 ID 查询操作日志 —— 直接委托给 Repository。
     * List<WarehouseLog> 中的泛型 <WarehouseLog> 保证列表元素类型安全。
     */
    public List<WarehouseLog> findByWarehouseId(Long warehouseId) {
        return warehouseLogRepository.findByWarehouseId(warehouseId);
    }

    /**
     * 记录一条操作日志 —— 组装 WarehouseLog 对象并持久化。
     *
     ★ 构造方法 vs setter：
       这里用 new WarehouseLog() + setXXX() 的方式赋值，
       也可以用带参构造方法或建造者模式（Builder Pattern）。
       setter 更灵活但可能忘记设必要字段，Builder 更安全。
       参考（Builder）：https://refactoring.guru/zh/design-patterns/builder
     */
    public void log(Long warehouseId, String operator, String message) {
        // ★ new WarehouseLog() — 调用无参构造方法创建对象
        //   然后用 setter 填充字段。这是最常见的 Java 对象组装方式。
        WarehouseLog warehouseLog = new WarehouseLog();
        warehouseLog.setWarehouseId(warehouseId);
        warehouseLog.setOperator(operator);
        warehouseLog.setMessage(message);
        // ★ 委托给 Repository 做持久化（insert into 数据库）
        warehouseLogRepository.save(warehouseLog);
    }

    public void deleteByWarehouseId(Long warehouseId) {
        warehouseLogRepository.deleteByWarehouseId(warehouseId);
    }
}