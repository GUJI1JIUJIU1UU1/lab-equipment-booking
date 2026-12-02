package com.lab.share.auth.dto;

public record ApiResponse<T>(int code, String msg, T data) {
  public static <T> ApiResponse<T> ok(String msg, T data) {
    return new ApiResponse<>(200, msg, data);
  }

  public static ApiResponse<Void> ok(String msg) {
    return new ApiResponse<>(200, msg, null);
  }
}
