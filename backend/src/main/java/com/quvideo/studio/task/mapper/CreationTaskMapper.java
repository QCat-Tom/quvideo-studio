package com.quvideo.studio.task.mapper;

import com.quvideo.studio.task.entity.CreationTaskEntity;
import com.quvideo.studio.task.entity.CreationTaskView;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CreationTaskMapper {

    int insert(CreationTaskEntity task);

    /** 进入某阶段：仅 QUEUED / PROCESSING 可被推进，返回 0 表示任务已终结 */
    int updateStage(@Param("taskId") String taskId, @Param("stage") String stage);

    int updateSucceeded(@Param("taskId") String taskId, @Param("resultUrl") String resultUrl);

    int updateFailed(@Param("taskId") String taskId, @Param("stage") String stage, @Param("reason") String reason);

    /** 服务启动时把因重启中断的未完成任务统一置为失败 */
    int failInterruptedTasks(@Param("reason") String reason);

    CreationTaskView selectViewByIdAndUserId(@Param("taskId") String taskId, @Param("userId") Long userId);

    List<CreationTaskView> selectViewsByUserId(@Param("userId") Long userId);

    String selectTemplateCoverUrl(@Param("taskId") String taskId);
}
