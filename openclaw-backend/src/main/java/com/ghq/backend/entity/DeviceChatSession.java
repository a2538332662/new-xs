package com.ghq.backend.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 设备聊天主会话。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("device_chat_session")
public class DeviceChatSession extends BaseEntity {

    @TableField("device_uuid")
    private String deviceUuid;

    @TableField("owner_user_id")
    private Long ownerUserId;

    @TableField("session_id")
    private String sessionId;

    @TableField("session_status")
    private String sessionStatus;

    private String source;

    @TableField("last_message_time")
    private LocalDateTime lastMessageTime;

    @TableField("last_reply_time")
    private LocalDateTime lastReplyTime;

    @TableField("reset_count")
    private Integer resetCount;
}
