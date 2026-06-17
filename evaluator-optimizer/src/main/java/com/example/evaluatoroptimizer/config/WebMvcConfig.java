package com.example.evaluatoroptimizer.config;

import com.example.evaluatoroptimizer.interceptor.ApiCallInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring MVC 配置 - 注册 API 调用拦截器
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final ApiCallInterceptor apiCallInterceptor;

    public WebMvcConfig(ApiCallInterceptor apiCallInterceptor) {
        this.apiCallInterceptor = apiCallInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(apiCallInterceptor)
                .addPathPatterns("/api/**")          // 拦截所有 /api/** 请求
                .excludePathPatterns("/api/stats/**"); // 排除统计查询接口，避免无限循环
    }
}
