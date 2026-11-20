package com.demo.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 工具类
 *
 * 说明：
 * 1. 负责生成 token
 * 2. 负责解析 token
 * 3. 后面做登录拦截器时，也会继续复用这个工具类
 */
@Component
public class JwtUtils {

    /**
     * JWT 签名密钥
     *
     * 注意：
     * 1. HS256 至少需要 32 字节长度的密钥
     * 2. 当前先用 application.yml 中的长字符串
     * 3. 后面生产环境建议改成真正随机密钥
     */
    @Value("${jwt.secret-key}")
    private String secretKey;

    /**
     * token 过期时间，单位：秒
     */
    @Value("${jwt.expire-seconds}")
    private long expireSeconds;

    /**
     * 签发者
     */
    @Value("${jwt.issuer}")
    private String issuer;

    /**
     * 获取签名密钥对象
     *
     * 这里把配置文件中的字符串转成字节数组，
     * 再交给 JJWT 生成符合要求的 SecretKey。
     */
    private SecretKey getSignKey() {
        return Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成 JWT token
     *
     * token 里放入了：
     * 1. subject：用户 id
     * 2. userId：用户 id
     * 3. username：用户名
     * 4. roleCode：角色编码
     *
     * 为什么把角色也放进 token：
     * 1. 当前阶段做轻量版角色控制，拦截器解析 token 后就能直接拿到角色
     * 2. 后续权限判断不需要每次都再查数据库
     *
     * 注意：
     * 1. 这意味着角色是 token 的“快照”
     * 2. 如果数据库里改了用户角色，旧 token 不会立即变
     * 3. 所以改角色后，用户需要重新登录拿新 token
     */
    public String generateToken(Long userId, String username, String roleCode) {
        Date now = new Date();
        Date expireTime = new Date(now.getTime() + expireSeconds * 1000);

        return Jwts.builder()
                .subject(String.valueOf(userId))
                .issuer(issuer)
                .issuedAt(now)
                .expiration(expireTime)
                .claim("userId", userId)
                .claim("username", username)
                .claim("roleCode", roleCode)
                .signWith(getSignKey())
                .compact();
    }

    /**
     * 解析 token，返回 claims
     *
     * 说明：
     * 1. 如果 token 非法、过期、签名不对，这里会抛异常
     * 2. 后面拦截器里就可以靠这个方法校验 token
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getSignKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}