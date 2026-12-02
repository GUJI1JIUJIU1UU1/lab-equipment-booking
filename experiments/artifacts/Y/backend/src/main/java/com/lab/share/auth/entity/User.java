package com.lab.share.auth.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "sys_user",
    uniqueConstraints = @UniqueConstraint(name = "uk_sys_user_username", columnNames = "user_name"))
public class User {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long userId;

  @Column(name = "user_name", nullable = false, length = 64)
  private String userName;

  @Column(nullable = false, length = 100)
  private String password;

  @Column(nullable = false, length = 30)
  private String nickName;

  @Column(length = 50)
  private String email;

  @Column(length = 11)
  private String phonenumber;

  @Column(length = 1)
  private String sex = "2";

  @Column(nullable = false, length = 10)
  private String role = "user";

  @Column(nullable = false, length = 1)
  private String status = "0";

  @Column(nullable = false, updatable = false)
  private Instant createdAt;

  @Column(nullable = false)
  private Instant updatedAt;

  @PrePersist
  void onCreate() {
    createdAt = updatedAt = Instant.now();
  }

  @PreUpdate
  void onUpdate() {
    updatedAt = Instant.now();
  }

  public Long getUserId() {
    return userId;
  }

  public void setUserId(Long v) {
    userId = v;
  }

  public String getUserName() {
    return userName;
  }

  public void setUserName(String v) {
    userName = v;
  }

  @JsonIgnore
  public String getPassword() {
    return password;
  }

  public void setPassword(String v) {
    password = v;
  }

  public String getNickName() {
    return nickName;
  }

  public void setNickName(String v) {
    nickName = v;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String v) {
    email = v;
  }

  public String getPhonenumber() {
    return phonenumber;
  }

  public void setPhonenumber(String v) {
    phonenumber = v;
  }

  public String getSex() {
    return sex;
  }

  public void setSex(String v) {
    sex = v;
  }

  public String getRole() {
    return role;
  }

  public void setRole(String v) {
    role = v;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String v) {
    status = v;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }
}
