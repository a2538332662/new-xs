package com.ghq.backend.dto.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 远程命令请求。
 */
@Data
public class RemoteCommandRequest {

    @NotBlank(message = "deviceUuid不能为空")
    private String deviceUuid;

    @NotBlank(message = "command不能为空")
    private String command;

    private List<String> args;

    @NotNull(message = "timeoutSec不能为空")
    private Integer timeoutSec;

    private String workDir;

    private String operator;

    private String reason;
}
