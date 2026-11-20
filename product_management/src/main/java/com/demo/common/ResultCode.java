package com.demo.common;

/**
 * 统一状态码枚举
 *
 * 说明：
 * 1. 这个枚举专门管理项目里常用的响应状态码和默认提示语。
 * 2. 后面不建议在代码里到处手写 200、400、500 这种“魔法数字”。
 * 3. 统一放到这里，后续维护最方便。
 */
public enum ResultCode {

    SUCCESS(200, "success"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未登录或用户名密码错误"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    CONFLICT(409, "数据冲突"),
    ERROR(500, "服务器内部异常");

    /**
     * 业务状态码
     */
    private final Integer code;

    /**
     * 默认提示信息
     */
    private final String message;

    ResultCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    public Integer getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}