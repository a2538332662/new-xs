package com.clashcube.api.auth;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 合并小程序（openId）与站点（email/password）登录请求体，按字段分流。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class LoginPayload {
  private String openId;
  private String nickname;
  private String avatarUrl;
  private String email;
  private String password;

  public String getOpenId() {
    return openId;
  }

  public void setOpenId(String openId) {
    this.openId = openId;
  }

  public String getNickname() {
    return nickname;
  }

  public void setNickname(String nickname) {
    this.nickname = nickname;
  }

  public String getAvatarUrl() {
    return avatarUrl;
  }

  public void setAvatarUrl(String avatarUrl) {
    this.avatarUrl = avatarUrl;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public String getPassword() {
    return password;
  }

  public void setPassword(String password) {
    this.password = password;
  }
}
