package com.example.fin.common;

import com.example.fin.exception.BizException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.util.stream.Collectors;

// 全局异常处理类
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 业务异常：返回我们自己定义的 code */
    @ExceptionHandler(BizException.class)
    public Result<Void> handleBiz(BizException e) {
        log.warn("业务异常 code={} msg={}", e.getCode(), e.getMessage());
        return Result.error(e.getCode(), e.getMessage());
    }
    /** ② @Valid 校验失败（配合 DTO 上的 @NotNull 之类用） */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValid(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        log.warn("参数校验失败: {}", msg);
        return Result.error(1001, msg);
    }

    /** ③ 参数类型不对：?startDate=abc 传不进 LocalDate */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Result<Void> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        String msg = "参数格式不正确: " + e.getName() + "=" + e.getValue();
        log.warn(msg);
        return Result.error(1001, msg);
    }

    /** ④ 缺少必填参数：@RequestParam 没传 */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public Result<Void> handleMissingParam(MissingServletRequestParameterException e) {
        String msg = "缺少必要参数: " + e.getParameterName();
        log.warn(msg);
        return Result.error(1001, msg);
    }

    /** ⑤ 上传文件超过 max-file-size（yml 里那个 10MB） */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<Void> handleMaxSize(MaxUploadSizeExceededException e) {
        log.warn("文件过大: {}", e.getMessage());
        return Result.error(1003, "文件不能超过 10MB");
    }


    /** ⑥ multipart 请求里没有 file 这个 part */
    @ExceptionHandler(MissingServletRequestPartException.class)
    public Result<Void> handleMissingPart(MissingServletRequestPartException e) {
        String msg = "缺少上传参数: " + e.getRequestPartName();
        log.warn(msg);
        return Result.error(1001, msg);
    }

    /** 兜底：所有没预料到的异常 */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleOther(Exception e) {
        log.error("系统异常", e);
        return Result.error(9999, "系统繁忙，请稍后重试");
    }
}