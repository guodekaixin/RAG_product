package com.demo.service;

import java.util.Map;

public interface CaptchaService {

    Map<String, Object> generate();

    void verify(String captchaId, String code);
}
