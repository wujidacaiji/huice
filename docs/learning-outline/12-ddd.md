# 12. DDD 基础

## 12.1 为什么需要分层

没有分层时，Controller 里写 SQL、写业务逻辑、写缓存——一个类几千行，谁改谁崩。

分层 = 不同职责的代码放在不同包中，**上层依赖下层**。

## 12.2 四层架构

```
┌───────────────────────────────────────────┐
│  interfaces  —  接口层                     │
│  Controller, VO                           │
│  只做：接收 HTTP 请求、参数校验、返回 VO     │
├───────────────────────────────────────────┤
│  application  —  应用层                    │
│  ApplicationService                       │
│  只做：事务编排（调领域层，不管业务逻辑）      │
├───────────────────────────────────────────┤
│  domain  —  领域层 ★ 核心                 │
│  entity, repository 接口, service         │
│  做：核心业务逻辑，不依赖框架/数据库          │
├───────────────────────────────────────────┤
│  infrastructure  —  基础设施层             │
│  Mapper, Redis, config                    │
│  做：具体技术实现（MyBatis、Redisson 等）    │
└───────────────────────────────────────────┘
```

## 12.3 示例：保存仓库的调用链

```java
// interfaces/WarehouseApi.java
@PostMapping("/save")
public ApiResult<Void> save(@RequestBody Warehouse warehouse) {
    service.save(warehouse);          // 只是调用，不做任何业务
    return ApiResult.ok();
}

// application/WarehouseApplicationService.java
@Transactional
public void save(Warehouse warehouse) {
    warehouse.initDefaults();          // 领域对象自己初始化
    repository.save(warehouse);        // 调用仓储接口
    // 不包含具体数据库操作逻辑
}

// domain/model/entity/Warehouse.java（充血模型）
public class Warehouse {
    private Long id;
    private String warehouseCode;
    private Integer status;

    public void initDefaults() {                 // 业务行为
        this.id = IdGenerator.nextId();
        this.status = WarehouseStatus.ENABLED.getCode();
        this.createTime = LocalDateTime.now();
    }
}

// infrastructure/mapper/WarehouseMapper.java（具体实现）
@Mapper
public interface IWarehouseMapper extends BaseMapper<WarehouseEntity> {
    // 具体数据库操作
}
```

## 12.4 充血模型 vs 贫血模型

```java
// 贫血模型：只有 getter/setter，业务逻辑散落在 Service 中
public class Warehouse {
    private Long id;
    private String warehouseCode;
    // 只有 getter/setter
}

// 充血模型：对象包含数据 + 行为
public class Warehouse {
    private Long id;
    private String warehouseCode;

    public void initDefaults() { ... }          // 行为在实体中
    public String computeChangeMessage(Warehouse old) { ... }  // 比较变更
}
```

> 充血模型的好处：业务逻辑内聚在实体中，Service 只做编排。

## 12.5 核心概念

| 概念 | 说明 | 项目示例 |
|------|------|---------|
| Entity | 有唯一 ID 的业务对象 | `Warehouse.java` |
| VO | 界面展示用的数据传输对象 | `WarehouseVO.java` |
| Repository | 仓储接口（领域层定义，基础设施层实现） | `IWarehouseRepository` / `WarehouseRepositoryImpl` |
| Domain Service | 涉及多个实体的业务逻辑 | `WarehouseLogDomainService.java` |
| 应用服务 | 薄层，只做编排和事务 | `WarehouseApplicationService.java` |
