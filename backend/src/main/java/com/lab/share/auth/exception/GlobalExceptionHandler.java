package com.lab.share.auth.exception;

import com.lab.share.auth.dto.ErrorResponse;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {
  private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(ApiException.class)
  ResponseEntity<ErrorResponse> api(ApiException e) {
    return error(e.getCode(), e.getMessage(), e.getBizCode());
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<ErrorResponse> validation(MethodArgumentNotValidException e) {
    var first = e.getBindingResult().getFieldErrors().stream().findFirst();
    return error(
        400, first.map(f -> f.getField() + " " + f.getDefaultMessage()).orElse("输入不合法"), null);
  }

  @ExceptionHandler({
    ConstraintViolationException.class,
    org.springframework.web.bind.MissingServletRequestParameterException.class,
    MethodArgumentTypeMismatchException.class,
    HttpMessageNotReadableException.class,
    HttpRequestMethodNotSupportedException.class
  })
  ResponseEntity<ErrorResponse> badRequest(Exception e) {
    return error(400, "请求格式、字段或参数不合法", null);
  }

  @ExceptionHandler(AccessDeniedException.class)
  ResponseEntity<ErrorResponse> forbidden() {
    return error(403, "没有操作权限", null);
  }

  @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
  ResponseEntity<ErrorResponse> missing() {
    return error(404, "资源不存在", null);
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<ErrorResponse> other(Exception e) {
    LOG.error("Unhandled server failure: {}", e.getClass().getSimpleName());
    return error(500, "服务器内部错误", null);
  }

  private ResponseEntity<ErrorResponse> error(int code, String msg, String bizCode) {
    return ResponseEntity.status(code).body(new ErrorResponse(code, msg, bizCode));
  }
}
