package com.quvideo.studio.task.mapper;

import com.quvideo.studio.task.entity.TaskAssetFileView;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TaskAssetMapper {

    int insertBatch(@Param("taskId") String taskId, @Param("assetIds") List<String> assetIds);

    List<TaskAssetFileView> selectFileViewsByTaskId(@Param("taskId") String taskId);
}
