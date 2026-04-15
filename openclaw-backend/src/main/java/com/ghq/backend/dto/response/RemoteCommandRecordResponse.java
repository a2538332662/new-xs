package com.ghq.backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 远程命令记录响应。
 */
@Data
@Builder
public class RemoteCommandRecordResponse {

    private String deviceUuid;
    private String commandId;
    private String batchId;
    private String commandText;
    private Integer timeoutSec;
    private String operator;
    private String reason;
    private String status;
    private Integer exitCode;
    private String stdoutText;
    private String stderrText;
    private Boolean stdoutTruncated;
    private Boolean stderrTruncated;
    private Long startedAt;
    private Long finishedAt;
    private Long durationMs;
    private String message;
    private String errorCode;
    private String errorMessage;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
