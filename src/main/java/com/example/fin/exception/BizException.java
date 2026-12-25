package com.example.fin.exception;


import lombok.Getter;


//自定义业务异常
@Getter
public class BizException extends RuntimeException {
    private final int code;

    public BizException(int code, String msg) {
        super(msg);
        this.code = code;
    }
}