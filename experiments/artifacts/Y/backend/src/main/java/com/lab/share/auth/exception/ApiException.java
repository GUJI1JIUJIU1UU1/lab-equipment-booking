package com.lab.share.auth.exception;

public class ApiException extends RuntimeException {
  private static final long serialVersionUID = 1L;
  private final int code;
  private final String bizCode;

  public ApiException(int code, String msg) {
    this(code, msg, null);
  }

  public ApiException(int code, String msg, String bizCode) {
    super(msg);
    this.code = code;
    this.bizCode = bizCode;
  }

  public int getCode() {
    return code;
  }

  public String getBizCode() {
    return bizCode;
  }
}
