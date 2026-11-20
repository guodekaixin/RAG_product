package com.demo.exception;

import com.demo.common.ResultCode;

/**
 * 自定义业务异常
 *
 * 说明：
 * 1. 这个异常不是系统崩溃异常，而是“业务不允许继续执行”的异常。
 * 2. 例如：商品不存在、用户名重复、分类下还有商品不能删除。
 * 3. 它除了 message，还会额外保存一个业务状态码 code。
 */
public class BusinessException extends RuntimeException {

    /**
     * 业务状态码
     */
    private final Integer code;

    /**
     * 只传提示信息时，默认按 500 处理
     */
    public BusinessException(String message) {
        super(message);
        this.code = ResultCode.ERROR.getCode();
    }

    /**
     * 传枚举和自定义消息
     */
    public BusinessException(ResultCode resultCode, String message) {
        super(message);
        this.code = resultCode.getCode();
    }

    /**
     * 传枚举，直接使用枚举默认消息
     */
    public BusinessException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.code = resultCode.getCode();
    }

    public Integer getCode() {
        return code;
    }
}