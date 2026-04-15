package com.ghq.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ghq.backend.entity.UserDeviceBind;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户设备绑定 Mapper。
 */
@Mapper
public interface UserDeviceBindMapper extends BaseMapper<UserDeviceBind> {
}
