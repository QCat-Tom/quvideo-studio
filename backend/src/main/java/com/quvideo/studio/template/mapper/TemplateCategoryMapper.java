package com.quvideo.studio.template.mapper;

import com.quvideo.studio.template.entity.TemplateCategoryEntity;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface TemplateCategoryMapper {

    List<TemplateCategoryEntity> selectAllOrdered();
}
