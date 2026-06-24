package com.huice.study.setting.domain.service;

import com.huice.study.setting.domain.model.entity.WarehouseWorker;
import com.huice.study.setting.domain.repository.IWarehouseWorkerRepository;
import com.huice.study.support.core.IdGenerator;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 仓管员领域服务 —— 处理仓管员的新增、更新、删除业务逻辑。
 *
 * ★ 为什么把仓管员单独一个 Service？因为"仓管员"有独立的业务逻辑（批量保存、差异更新等），
 *   放在 WarehouseService 里会导致类过于臃肿——单一职责原则（SRP）。
 * 学习单一职责原则：https://www.baeldung.com/solid-principles
 */
@Service
public class WarehouseWorkerDomainService {

    @Resource
    private IWarehouseWorkerRepository warehouseWorkerRepository;

    public List<WarehouseWorker> findByWarehouseId(Long warehouseId) {
        return warehouseWorkerRepository.findByWarehouseId(warehouseId);
    }

    /**
     * 批量保存仓管员（新增场景）。
     *
     * 用 for 循环遍历 List<WarehouseWorker>，对每个 worker 补全 warehouseId 和默认值，
     * 然后一次性批量插入——一次数据库交互插多条，性能远优于逐条 insert。
     *
     * if (workers == null || workers.isEmpty()) —— 防御性判断，空列表直接返回。
     * 为什么需要？前端可能不传 workers 字段，此时 workers 为 null，不检查会空指针。
     */
    public void saveWorkers(Long warehouseId, List<WarehouseWorker> workers) {
        if (workers == null || workers.isEmpty()) {
            return;
        }
        List<WarehouseWorker> workersToSave = new ArrayList<>();
        for (WarehouseWorker worker : workers) {
            worker.setWarehouseId(warehouseId);
            if (worker.getId() == null || worker.getId() < 0) {
                worker.initDefaults();
            }
            workersToSave.add(worker);
        }
        warehouseWorkerRepository.saveBatch(workersToSave);
    }

    /**
     * 差异更新仓管员 —— 这个算法比较经典，理解它 = 理解"集合的差集"。
     *
     * 思路：
     *   ① 查出数据库中该仓库已有的仓管员列表（existingWorkers）
     *   ② 与前端传来的最新列表（workers）做对比：
     *      - 新加的（id 为空或 <0）→ 插入
     *      - 已有的（id 匹配）→ 更新
     *      - 被删的（旧的 id 不在新列表中）→ 删除
     *   ★ 为什么这么做？而不是先全删再全插？
     *     如果先删再插，会丢失已有记录的 ID（前端可能绑定了这些 ID 做其他操作）。
     *
     * 学习 Stream API（.stream().map().collect()）：
     *   https://www.baeldung.com/java-8-streams
     */
    public void updateWorkers(Long warehouseId, List<WarehouseWorker> workers) {
        if (workers == null || workers.isEmpty()) {
            deleteWorkers(warehouseId);
            return;
        }

        // ★ Stream API：函数式编程风格。
        //   existingWorkers.stream() → 转为 Stream 流
        //   .map(WarehouseWorker::getId) → 映射：worker → worker.getId()
        //   .collect(Collectors.toList()) → 收集为 List
        List<WarehouseWorker> existingWorkers = warehouseWorkerRepository.findByWarehouseId(warehouseId);
        List<Long> existingIds = existingWorkers.stream().map(WarehouseWorker::getId).collect(Collectors.toList());

        List<Long> updateIds = new ArrayList<>();
        List<WarehouseWorker> toInsert = new ArrayList<>();
        List<WarehouseWorker> toUpdate = new ArrayList<>();
        List<Long> toDelete = new ArrayList<>();

        for (WarehouseWorker worker : workers) {
            // id 为 null 或负数 → 新增
            if (worker.getId() == null || worker.getId() < 0) {
                worker.initDefaults();
                worker.setWarehouseId(warehouseId);
                worker.setId(IdGenerator.nextId());
                toInsert.add(worker);
            } else {
                updateIds.add(worker.getId());
                toUpdate.add(worker);
            }
        }

        // 在现有 ID 中查找不在新列表中的 → 这些是要删除的
        for (Long existingId : existingIds) {
            if (!updateIds.contains(existingId)) {
                toDelete.add(existingId);
            }
        }

        if (!toDelete.isEmpty()) {
            warehouseWorkerRepository.deleteByIds(toDelete);
        }
        if (!toInsert.isEmpty()) {
            warehouseWorkerRepository.saveBatch(toInsert);
        }
        if (!toUpdate.isEmpty()) {
            warehouseWorkerRepository.updateBatch(toUpdate);
        }
    }

    public void deleteWorkers(Long warehouseId) {
        warehouseWorkerRepository.deleteByWarehouseId(warehouseId);
    }
}
