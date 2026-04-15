package com.ghq.backend.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户设备绑定表。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user_device_bind")
public class UserDeviceBind extends BaseEntity {

    @TableField("user_id")
    private Long userId;

    @TableField("device_id")
    private Long deviceId;

    @TableField("bind_status")
    private String bindStatus;
}
