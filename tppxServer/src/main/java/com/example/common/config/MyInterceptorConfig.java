package com.example.common.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class MyInterceptorConfig implements WebMvcConfigurer {
    private final ObjectMapper json;

    public MyInterceptorConfig(ObjectMapper json) {
        this.json = json;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new MyInterceptor(json))
                .addPathPatterns("/end/page/**", "/adminInfo/**", "/yonghu/**", "/files/**",
                        "/toupiaobiaotiInfo/**", "/xuanxiangInfo/**", "/scoreInfo/**",
                        "/xinwentongzhiInfo/**", "/echarts/**", "/richtextInfo/**",
                        "/liuyanbanInfo/**", "/commentInfo/**", "/collectInfo/**")
                .excludePathPatterns("/end/page/login.html", "/adminInfo/register");
    }
}
