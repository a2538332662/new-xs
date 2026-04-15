package com.ghq.backend.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 设备信息表。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("device_info")
public class DeviceInfo extends BaseEntity {

    @TableField("device_uuid")
    private String deviceUuid;

    @TableField("device_name")
    private String deviceName;

    private String status;

    private Integer activated;

    @TableField("last_online_time")
    private LocalDateTime lastOnlineTime;

    @TableField("last_offline_time")
    private LocalDateTime lastOfflineTime;

    @TableField("last_client_ip")
    private String lastClientIp;

    @TableField("daemon_version")
    private String daemonVersion;
}
