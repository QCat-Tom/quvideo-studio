package com.quvideo.studio.auth.mapper;

import com.quvideo.studio.auth.entity.UserEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserMapper {

    UserEntity selectByUsername(@Param("username") String username);
}
