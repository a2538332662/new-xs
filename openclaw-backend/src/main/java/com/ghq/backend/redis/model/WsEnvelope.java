package com.ghq.backend.redis.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 项目协议通用消息信封。
 *
 * @param <T> 载荷类型
 */
@Data
public class WsEnvelope<T> {

    @JsonProperty("msg_id")
    private String msgId;
    private String type;
    private Long timestamp;
    private T payload;
}
