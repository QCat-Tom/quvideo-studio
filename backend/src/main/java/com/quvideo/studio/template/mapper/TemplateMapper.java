package com.quvideo.studio.template.mapper;

import com.quvideo.studio.template.entity.TemplateEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TemplateMapper {

    List<TemplateEntity> selectEnabled(@Param("category") String category);

    TemplateEntity selectEnabledById(@Param("id") String id);
}
