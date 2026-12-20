package com.quvideo.studio.asset.mapper;

import com.quvideo.studio.asset.entity.UploadedAssetEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UploadedAssetMapper {

    int insert(UploadedAssetEntity asset);

    UploadedAssetEntity selectByIdAndUserId(@Param("id") String id, @Param("userId") Long userId);
}
