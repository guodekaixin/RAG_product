package com.demo.service.impl;

import com.demo.common.ResultCode;
import com.demo.exception.BusinessException;
import com.demo.service.CaptchaService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class CaptchaServiceImpl implements CaptchaService {

    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final String KEY_PREFIX = "captcha:";
    private static final long TTL_MINUTES = 5;

    private final StringRedisTemplate redisTemplate;
    private final SecureRandom random = new SecureRandom();

    @Value("${app.captcha.enabled:true}")
    private boolean enabled;

    public CaptchaServiceImpl(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public Map<String, Object> generate() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            sb.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        String code = sb.toString();
        String captchaId = UUID.randomUUID().toString().replace("-", "");
        redisTemplate.opsForValue().set(KEY_PREFIX + captchaId, code, TTL_MINUTES, TimeUnit.MINUTES);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("captchaId", captchaId);
        out.put("image", "data:image/svg+xml;base64," + Base64.getEncoder()
                .encodeToString(svg(code).getBytes(StandardCharsets.UTF_8)));
        out.put("enabled", enabled);
        return out;
    }

    @Override
    public void verify(String captchaId, String code) {
        if (!enabled) {
            return;
        }
        if (!StringUtils.hasText(captchaId) || !StringUtils.hasText(code)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请输入验证码");
        }
        String key = KEY_PREFIX + captchaId;
        String expected = redisTemplate.opsForValue().get(key);
        redisTemplate.delete(key);
        if (expected == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "验证码已过期，请刷新");
        }
        if (!expected.equalsIgnoreCase(code.trim())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "验证码错误");
        }
    }

    private String svg(String code) {
        StringBuilder sb = new StringBuilder();
        sb.append("<svg xmlns='http://www.w3.org/2000/svg' width='120' height='40'>");
        sb.append("<rect width='120' height='40' fill='#f1f5f9'/>");
        for (int i = 0; i < 5; i++) {
            int x1 = random.nextInt(120), y1 = random.nextInt(40);
            int x2 = random.nextInt(120), y2 = random.nextInt(40);
            sb.append("<line x1='").append(x1).append("' y1='").append(y1)
                    .append("' x2='").append(x2).append("' y2='").append(y2)
                    .append("' stroke='#cbd5e1' stroke-width='1'/>");
        }
        int x = 14;
        for (char c : code.toCharArray()) {
            int rotate = random.nextInt(20) - 10;
            sb.append("<text x='").append(x).append("' y='28' font-family='monospace' font-size='22' font-weight='bold' fill='#334155' transform='rotate(")
                    .append(rotate).append(" ").append(x).append(" 28)'>").append(c).append("</text>");
            x += 24;
        }
        sb.append("</svg>");
        return sb.toString();
    }
}
