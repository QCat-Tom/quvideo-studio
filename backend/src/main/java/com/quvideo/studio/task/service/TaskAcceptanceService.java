package com.quvideo.studio.task.service;

import com.quvideo.studio.task.entity.CreationTaskEntity;
import com.quvideo.studio.task.mapper.CreationTaskMapper;
import com.quvideo.studio.task.mapper.TaskAssetMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 受理落库：任务与素材关联必须同一事务写入。
 */
@Service
public class TaskAcceptanceService {

    private final CreationTaskMapper creationTaskMapper;
    private final TaskAssetMapper taskAssetMapper;

    public TaskAcceptanceService(CreationTaskMapper creationTaskMapper, TaskAssetMapper taskAssetMapper) {
        this.creationTaskMapper = creationTaskMapper;
        this.taskAssetMapper = taskAssetMapper;
    }

    @Transactional
    public void persist(CreationTaskEntity task, List<String> assetIds) {
        creationTaskMapper.insert(task);
        taskAssetMapper.insertBatch(task.getId(), assetIds);
    }
}
