package com.demo.exception;

import com.demo.common.Result;
import com.demo.common.ResultCode;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器
 *
 * 说明：
 * 1. 统一拦截 Controller 抛出的异常。
 * 2. 保证成功和失败都返回统一结构。
 * 3. 参数异常、业务异常、系统异常分别处理。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理 @Valid / @RequestBody 触发的参数校验异常
     *
     * 例如：
     * - 用户名为空
     * - 商品价格小于等于 0
     * - 分类名称为空
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        String message = e.getBindingResult()
                .getFieldError()
                .getDefaultMessage();

        return Result.fail(ResultCode.BAD_REQUEST, message);
    }

    /**
     * 处理我们自己主动抛出的业务异常
     *
     * 例如：
     * - 用户名已存在
     * - 商品不存在
     * - 该分类下还有商品，不能删除
     */
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException e) {
        return Result.fail(e.getCode(), e.getMessage());
    }

    /**
     * 处理其他未知异常
     *
     * 例如：
     * - 空指针
     * - SQL 异常
     * - 代码 bug
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        e.printStackTrace();
        return Result.fail(ResultCode.ERROR, "服务器内部异常");
    }
}