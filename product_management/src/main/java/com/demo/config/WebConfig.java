package com.demo.config;

import com.demo.interceptor.LoginInterceptor;
import com.demo.interceptor.OperateLogInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置类
 *
 * 说明：
 * 1. 负责配置静态资源映射
 * 2. 负责注册登录拦截器
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${file.upload-path}")
    private String uploadPath;

    private final LoginInterceptor loginInterceptor;
    private final OperateLogInterceptor operateLogInterceptor;

    public WebConfig(LoginInterceptor loginInterceptor, OperateLogInterceptor operateLogInterceptor) {
        this.loginInterceptor = loginInterceptor;
        this.operateLogInterceptor = operateLogInterceptor;
    }

    /**
     * 配置本地上传文件的访问映射
     *
     * 例如：
     * 浏览器访问 /uploads/xxx.png
     * 实际去本地磁盘 uploadPath 目录下找文件
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + uploadPath);
    }

    /**
     * 注册登录拦截器
     *
     * excludePathPatterns 的意思是“这些路径不拦截”，因为：
     * 1. 注册接口本来就应该允许未登录访问
     * 2. 登录接口本来就应该允许未登录访问
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/users/register",
                        "/users/login",
                        "/captcha",
                        "/ai/parse-demand",
                        "/hello",
                        "/uploads/**",
                        "/api/cache/simple-status",
                        "/actuator/**",
                        "/v3/api-docs/**",
                        "/swagger-ui/**",
                        "/swagger-ui.html"
                );

        // 操作日志拦截器注册在登录拦截器之后：preHandle 晚于鉴权，afterCompletion 早于 UserContext 清理
        registry.addInterceptor(operateLogInterceptor)
                .addPathPatterns("/**");
    }
    /**
     * 配置跨域访问
     *
     * 为什么现在要加这个配置：
     * 1. 前端开发时，Vue 项目通常跑在 http://localhost:5173
     * 2. 后端项目跑在 http://localhost:8080
     * 3. 端口不同，浏览器就会认为这是跨域请求
     * 4. 如果后端不明确允许跨域，前端请求还没到 Controller，就会被浏览器拦住
     *
     * 为什么只放行 localhost:5173：
     * 1. 这是当前前端本地开发最常见的地址
     * 2. 先精确放行，避免一开始就写成 *
     * 3. 后面如果前端地址变化，再补充新的 origin
     *
     * allowedHeaders 里为什么要加 Authorization：
     * 1. 你的项目登录后要带 JWT token
     * 2. token 放在请求头 Authorization 里
     * 3. 如果这里不放行，前端带 token 请求时会被跨域机制拦下
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("http://localhost:5173")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(false)
                .maxAge(3600);   //设置预检请求（OPTIONS）的缓存时间为3600秒
    }
}