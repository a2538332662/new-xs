package com.ghq.backend.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户信息表。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user_info")
public class UserInfo extends BaseEntity {

    @TableField("open_id")
    private String openId;

    @TableField("union_id")
    private String unionId;

    @TableField("session_key")
    private String sessionKey;

    private String nickname;

    @TableField("avatar_url")
    private String avatarUrl;
}
