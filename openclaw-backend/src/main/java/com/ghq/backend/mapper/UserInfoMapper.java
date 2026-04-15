package com.ghq.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ghq.backend.entity.UserInfo;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户 Mapper。
 */
@Mapper
public interface UserInfoMapper extends BaseMapper<UserInfo> {
}
