package com.demo.interceptor;

import com.demo.entity.OperateLog;
import com.demo.mapper.OperateLogMapper;
import com.demo.utils.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.LocalDateTime;

/**
 * 后台写操作日志拦截器。
 * 只记录非 GET 且命中后台/商品/分类/上传路径的请求，避免聊天轮询刷屏。
 */
@Component
public class OperateLogInterceptor implements HandlerInterceptor {

    private static final String START_ATTR = "operateLogStart";

    private final OperateLogMapper operateLogMapper;

    public OperateLogInterceptor(OperateLogMapper operateLogMapper) {
        this.operateLogMapper = operateLogMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("GET".equalsIgnoreCase(request.getMethod()) || "OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (!shouldLog(request.getRequestURI())) {
            return true;
        }
        request.setAttribute(START_ATTR, System.currentTimeMillis());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        Object start = request.getAttribute(START_ATTR);
        if (start == null) {
            return;
        }
        try {
            OperateLog log = new OperateLog();
            log.setUserId(UserContext.getUserId());
            log.setUsername(UserContext.getUsername());
            String uri = request.getRequestURI();
            log.setUri(uri);
            log.setMethod(request.getMethod());
            log.setModule(moduleOf(uri));
            log.setAction(request.getMethod() + " " + uri);
            log.setIp(request.getRemoteAddr());
            String qs = request.getQueryString();
            log.setParams(qs == null ? null : qs.substring(0, Math.min(qs.length(), 1000)));
            log.setStatus(response.getStatus());
            log.setCostMs(System.currentTimeMillis() - (Long) start);
            log.setCreateTime(LocalDateTime.now());
            operateLogMapper.insert(log);
        } catch (Exception ignored) {
            // 日志失败不影响业务
        }
    }

    private boolean shouldLog(String uri) {
        return uri.startsWith("/admin/")
                || uri.startsWith("/products")
                || uri.startsWith("/categories")
                || uri.startsWith("/files/");
    }

    private String moduleOf(String uri) {
        String[] parts = uri.split("/");
        return parts.length > 1 ? parts[1] : "other";
    }
}
