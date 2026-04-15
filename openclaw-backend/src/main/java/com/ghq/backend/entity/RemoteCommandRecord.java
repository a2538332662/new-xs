package com.ghq.backend.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 远程命令记录。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("remote_command_record")
public class RemoteCommandRecord extends BaseEntity {

    @TableField("device_uuid")
    private String deviceUuid;

    @TableField("command_id")
    private String commandId;

    @TableField("batch_id")
    private String batchId;

    @TableField("command_text")
    private String commandText;

    @TableField("timeout_sec")
    private Integer timeoutSec;

    private String operator;

    private String reason;

    private String status;

    @TableField("exit_code")
    private Integer exitCode;

    @TableField("stdout_text")
    private String stdoutText;

    @TableField("stderr_text")
    private String stderrText;

    @TableField("stdout_truncated")
    private Integer stdoutTruncated;

    @TableField("stderr_truncated")
    private Integer stderrTruncated;

    @TableField("started_at")
    private Long startedAt;

    @TableField("finished_at")
    private Long finishedAt;

    @TableField("duration_ms")
    private Long durationMs;

    private String message;

    @TableField("error_code")
    private String errorCode;

    @TableField("error_message")
    private String errorMessage;
}
