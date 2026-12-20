package com.quvideo.studio.auth.mapper;

import com.quvideo.studio.auth.entity.UserEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

@Mapper
public interface UserSessionMapper {

    int insert(@Param("token") String token,
               @Param("userId") Long userId,
               @Param("expiresAt") LocalDateTime expiresAt);

    UserEntity selectValidSessionUser(@Param("token") String token);

    int deleteByToken(@Param("token") String token);
}
