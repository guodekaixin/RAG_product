package com.demo.interceptor;

import com.demo.common.ResultCode;
import com.demo.exception.BusinessException;
import com.demo.utils.JwtUtils;
import com.demo.utils.UserContext;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 登录拦截器
 *
 * 说明：
 * 1. 作用：拦截需要登录才能访问的接口
 * 2. 核心流程：
 *    - 从请求头里取出 token
 *    - 校验 token 是否存在
 *    - 校验 token 是否有效
 *    - 解析 token 中的 userId 和 username
 *    - 保存到 UserContext 中，供后续接口使用
 */
@Component
public class LoginInterceptor implements HandlerInterceptor {

    private final JwtUtils jwtUtils;

    public LoginInterceptor(JwtUtils jwtUtils) {
        this.jwtUtils = jwtUtils;
    }

    /**
     * 在 Controller 方法执行之前执行
     *
     * 返回 true：
     * - 表示放行，请求继续进入 Controller
     *
     * 抛出异常：
     * - 表示拦截失败，交给全局异常处理器统一返回
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 公开只读接口（游客可浏览商城）：有 token 就解析身份，没有也放行
        if (isPublicRead(request)) {
            tryFillContext(request);
            return true;
        }

        // 从请求头中获取 Authorization
        String authorization = request.getHeader("Authorization");

        // 如果请求头为空，说明根本没有带 token
        if (authorization == null || authorization.isBlank()) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "未登录，请先登录");
        }

        // 这里约定前端传的是：Bearer xxxxx
        if (!authorization.startsWith("Bearer ")) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "token 格式不正确");
        }

        // 去掉前缀 "Bearer "，拿到真正的 token
        String token = authorization.substring(7);

        try {
            // 解析 token，如果 token 非法、过期、签名错误，这里会抛异常
            Claims claims = jwtUtils.parseToken(token);

            // 从 claims 中取出我们登录时放进去的信息
            Object userIdObj = claims.get("userId");
            Object usernameObj = claims.get("username");
            Object roleCodeObj = claims.get("roleCode");

            if (userIdObj == null || usernameObj == null || roleCodeObj == null) {
                throw new BusinessException(ResultCode.UNAUTHORIZED, "token 无效");
            }

            // 保存到当前线程上下文中，后面 Controller / Service 可以直接取
            Long userId = Long.valueOf(userIdObj.toString());
            String username = usernameObj.toString();
            String roleCode = roleCodeObj.toString();

            UserContext.setUserId(userId);
            UserContext.setUsername(username);
            UserContext.setRoleCode(roleCode);
            return true;
        } catch (JwtException e) {
            // JJWT 官方异常体系里的异常，比如：
            // - token 过期
            // - token 签名错误
            // - token 格式非法
            throw new BusinessException(ResultCode.UNAUTHORIZED, "token 已失效，请重新登录");
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "token 无效");
        }
    }

    /**
     * 游客可访问的只读接口白名单（仅 GET）：
     * 商品列表/详情/热门、分类，保证未登录也能逛商城。
     */
    private boolean isPublicRead(HttpServletRequest request) {
        if (!"GET".equalsIgnoreCase(request.getMethod())) {
            return false;
        }
        String uri = request.getRequestURI();
        return uri.equals("/products")
                || uri.equals("/products/hot")
                || uri.matches("^/products/\\d+$")
                || uri.equals("/categories")
                || uri.startsWith("/categories/");
    }

    /** 可选身份解析：token 有效就写入上下文，无效则按游客继续 */
    private void tryFillContext(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return;
        }
        try {
            Claims claims = jwtUtils.parseToken(authorization.substring(7));
            Object userIdObj = claims.get("userId");
            Object usernameObj = claims.get("username");
            Object roleCodeObj = claims.get("roleCode");
            if (userIdObj != null && usernameObj != null && roleCodeObj != null) {
                UserContext.setUserId(Long.valueOf(userIdObj.toString()));
                UserContext.setUsername(usernameObj.toString());
                UserContext.setRoleCode(roleCodeObj.toString());
            }
        } catch (Exception ignored) {
            // 游客访问：忽略无效 token
        }
    }

    /**
     * 请求完成后执行
     *
     * 这里必须清理 ThreadLocal，避免线程复用导致数据串号。
     */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}