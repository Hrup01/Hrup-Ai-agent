package com.hrup.hrupaiagent.comment.exception;

import com.hrup.hrupaiagent.comment.result.ResultCode;
import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException{
    private final int code;

    public BusinessException(String msg) {
        super(msg);
        this.code = ResultCode.FAIL.getCode();
    }

    public BusinessException(int code, String msg) {
        super(msg);
        this.code = code;

}
    public BusinessException(ResultCode resultCode) {
        super(resultCode.getMsg());
        this.code = resultCode.getCode();
    }
    }

