package com.ghq.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ghq.backend.entity.DeviceInfo;
import com.ghq.backend.entity.UserDeviceBind;
import com.ghq.backend.enums.BindStatusEnum;
import com.ghq.backend.exception.BusinessException;
import com.ghq.backend.mapper.DeviceInfoMapper;
import com.ghq.backend.mapper.UserDeviceBindMapper;
import org.springframework.stereotype.Service;

/**
 * 设备归属辅助服务。
 */
@Service
public class DeviceOwnershipService {

    private final DeviceInfoMapper deviceInfoMapper;
    private final UserDeviceBindMapper userDeviceBindMapper;

    public DeviceOwnershipService(DeviceInfoMapper deviceInfoMapper, UserDeviceBindMapper userDeviceBindMapper) {
        this.deviceInfoMapper = deviceInfoMapper;
        this.userDeviceBindMapper = userDeviceBindMapper;
    }

    /**
     * 查询任一绑定用户。
     *
     * @param deviceUuid 设备 UUID
     * @return 用户 ID
     */
    public Long findAnyBoundUserId(String deviceUuid) {
        DeviceInfo deviceInfo = deviceInfoMapper.selectOne(new LambdaQueryWrapper<DeviceInfo>()
                .eq(DeviceInfo::getDeviceUuid, deviceUuid)
                .last("limit 1"));
        if (deviceInfo == null) {
            throw new BusinessException(404, "设备不存在");
        }
        UserDeviceBind bind = userDeviceBindMapper.selectOne(new LambdaQueryWrapper<UserDeviceBind>()
                .eq(UserDeviceBind::getDeviceId, deviceInfo.getId())
                .eq(UserDeviceBind::getBindStatus, BindStatusEnum.BOUND.name())
                .last("limit 1"));
        if (bind == null) {
            throw new BusinessException(404, "设备未绑定任何用户");
        }
        return bind.getUserId();
    }
}
