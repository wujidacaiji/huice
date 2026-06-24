package com.huice.study.setting.interfaces.web;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.huice.study.setting.application.WarehouseApplicationService;
import com.huice.study.setting.domain.model.entity.Warehouse;
import com.huice.study.setting.domain.model.entity.WarehouseLog;
import com.huice.study.setting.domain.model.entity.WarehouseWorker;
import com.huice.study.setting.domain.model.query.WarehouseQuery;
import com.huice.study.setting.domain.model.query.WorkerQuery;
import com.huice.study.setting.interfaces.web.vo.WarehouseVO;
import com.huice.study.setting.interfaces.web.vo.WarehouseWorkerVO;
import com.huice.study.support.domain.model.ApiResult;
import com.huice.study.support.domain.model.PagedResult;
import com.huice.study.support.interfaces.annotation.JsonArg;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 仓库管理 RESTful API，处理 HTTP 请求并返回 JSON。
 */
// @RestController = @Controller + @ResponseBody，所有方法返回 JSON，无需在每个方法上加 @ResponseBody
// 学习：https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-rest.html
@Slf4j
@RestController
// @RequestMapping：定义这个 Controller 下所有接口的 URL 公共前缀
// 比如 @PostMapping("/page") 对应完整的 POST URL = /api/setting/warehouse/page
// 学习：https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-requestmapping.html
@RequestMapping("/api/setting/warehouse")
// @Tag / @Operation（Swagger OpenAPI 注解）：自动生成 API 文档（在线接口文档工具）
// 启动项目后访问 http://localhost:8080/swagger-ui.html 即可看到所有接口
// 学习 Swagger：https://swagger.io/docs/specification/about/
@Tag(name = "仓库管理", description = "仓库信息CRUD接口")
public class WarehouseApi {

    @Resource
    private WarehouseApplicationService warehouseApplicationService;

    // @PostMapping("/page")：完整 URL = /api/setting/warehouse/page，处理 POST 请求
    // 虽然这是"查询"操作，因为请求体复杂（含筛选条件），项目统一用 POST 而非 GET
    // 学习 HTTP 方法：https://developer.mozilla.org/zh-CN/docs/Web/HTTP/Methods
    @PostMapping("/page")
    @Operation(summary = "分页查询仓库", operationId = "pageWarehouse")
    // @RequestBody：将 HTTP 请求中的 JSON 自动反序列化为 Java 对象（由 Jackson 库完成）
    // 例如前端 POST {"currentPage":1,"pageSize":10} 会自动填到 WarehouseQuery 对象中
    // 学习 @RequestBody：https://www.baeldung.com/spring-request-response-body
    public PagedResult<WarehouseVO> page(@RequestBody WarehouseQuery param) {
        IPage<Warehouse> page = warehouseApplicationService.queryPage(param);
        // Stream API 链式编程（Java 8 函数式特性）：
        //   .stream()               → 将集合转为流（Stream），每个元素逐一处理
        //   .map(WarehouseVO::of)    → 对每个 Warehouse 元素调用 WarehouseVO.of() 转为 VO
        //                               WarehouseVO::of 是"方法引用"，等价于 .map(w -> WarehouseVO.of(w))
        //   .collect(Collectors.toList()) → 把处理后的流收集回 List 集合
        // 学习 Java Stream API：https://docs.oracle.com/javase/tutorial/collections/streams/
        // 学习 Stream 教程：https://www.baeldung.com/java-8-streams
        List<WarehouseVO> voList = page.getRecords().stream()
                .map(WarehouseVO::of)
                .collect(Collectors.toList());
        return PagedResult.of(voList, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @PostMapping("/worker/page")
    public PagedResult<WarehouseWorkerVO> workerPage(@RequestBody WorkerQuery param) {

        List<WarehouseWorkerVO> voList = new ArrayList<>();

        WarehouseWorker worker1 = new WarehouseWorker();
        worker1.initDefaults();
        worker1.setWorkerNo("A");
        worker1.setWorkerName("a");

        WarehouseWorker worker2 = new WarehouseWorker();
        worker2.initDefaults();
        worker2.setWorkerNo("B");
        worker2.setWorkerName("b");

        WarehouseWorker worker3 = new WarehouseWorker();
        worker3.initDefaults();
        worker3.setWorkerNo("C");
        worker3.setWorkerName("c");

        voList.add(WarehouseWorkerVO.of(worker1));
        voList.add(WarehouseWorkerVO.of(worker2));
        voList.add(WarehouseWorkerVO.of(worker3));

        return PagedResult.of(voList, 3, 0, 10);
    }

    // @JsonArg（自定义注解）：从 JSON 请求体中提取指定字段值
    // 例如 POST body = {"id": 123}，则 @JsonArg Long id 得到 123
    // 实现原理：JsonArgumentResolver 实现了 HandlerMethodArgumentResolver 接口
    // 相比 @RequestParam（URL 参数），@JsonArg 从 JSON body 中取字段，适合 POST 请求
    @PostMapping("/get")
    @Operation(summary = "获取单个仓库", operationId = "getWarehouse")
    public ApiResult<WarehouseVO> get(@JsonArg Long id) {
        if (id == null) {
            return ApiResult.fail("参数id不能为空");
        }
        Warehouse warehouse = warehouseApplicationService.getWarehouse(id);
        if (warehouse == null) {
            return ApiResult.fail("仓库不存在");
        }
        return ApiResult.ok(WarehouseVO.of(warehouse));
    }

    // @PostMapping("/create")：URL = /api/setting/warehouse/create
    // 遵循 RESTful 风格：post 表示"创建"，项目统一用 POST 处理写操作
    // 学习 RESTful API 设计：https://restfulapi.net/
    @PostMapping("/create")
    @Operation(summary = "新建仓库", operationId = "createWarehouse")
    // @RequestBody Warehouse warehouse：前端 POST 的 JSON 数据自动填充到这个对象
    // Spring 通过 Jackson 库根据字段名匹配（如 JSON 的 "warehouseName" 对应 warehouse.setWarehouseName()）
    // 需要被转的对象必须有 getter/setter（Lombok @Getter @Setter 自动生成）
    public ApiResult<Long> create(@RequestBody Warehouse warehouse) {

        log.info("warehouse create {}",warehouse);

        Long id = warehouseApplicationService.createWarehouse(warehouse);
        return ApiResult.ok(id);
    }

    // @PostMapping("/update")：更新操作，HTTP 规范推荐 PUT/PATCH，但项目统一用 POST 保持简单
    @PostMapping("/update")
    @Operation(summary = "修改仓库", operationId = "updateWarehouse")
    // @RequestBody：与 create 相同，前端传完整或部分字段，Spring 反序列化为 Warehouse 对象
    public ApiResult<Void> update(@RequestBody Warehouse warehouse) {
        if (warehouse.getId() == null) {
            return ApiResult.fail("参数id不能为空");
        }
        warehouseApplicationService.updateWarehouse(warehouse.getId(), warehouse);
        return ApiResult.ok();
    }

    // 删除接口：同样用 POST + @JsonArg 从 JSON 体中取 id
    @PostMapping("/delete")
    @Operation(summary = "删除仓库", operationId = "deleteWarehouse")
    // @JsonArg Long id：前端 POST {"id": 123}，框架从 JSON 中提取 id 字段
    public ApiResult<Void> delete(@JsonArg Long id) {
        if (id == null) {
            return ApiResult.fail("参数id不能为空");
        }
        warehouseApplicationService.deleteWarehouse(id);
        return ApiResult.ok();
    }

    // 日志查询：@PostMapping("/log/list") → URL = /api/setting/warehouse/log/list
    // 注意这个接口直接返回 List<WarehouseLog>（领域对象），没有转 VO
    // 在简单场景下可以这样做，但推荐也转为 VO 统一封装
    @PostMapping("/log/list")
    @Operation(summary = "查询仓库操作日志", operationId = "getWarehouseLogs")
    public ApiResult<List<WarehouseLog>> getLogs(@JsonArg Long warehouseId) {
        if (warehouseId == null) {
            return ApiResult.fail("参数warehouseId不能为空");
        }
        List<WarehouseLog> logs = warehouseApplicationService.getWarehouseLogs(warehouseId);
        return ApiResult.ok(logs);
    }
}
