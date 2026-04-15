package com.ghq.backend.redis.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 远程命令下行载荷。
 */
@Data
@Builder
public class RemoteCmdPayload {

    @JsonProperty("command_id")
    private String commandId;
    private String command;
    private List<String> args;
    @JsonProperty("timeout_sec")
    private Integer timeoutSec;
    @JsonProperty("work_dir")
    private String workDir;
    private String operator;
    private String reason;
}

