package com.example.sims.config;

import com.example.sims.interceptor.LoginInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 配置类
 * <p>
 * 主要完成两件事：
 * 1. 注册登录拦截器，并设置不需要拦截的地址（登录页、注册页、静态资源、登录接口）；
 * 2. 配置静态资源映射，让浏览器可以直接访问 static 目录下的页面。
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final LoginInterceptor loginInterceptor;

    public WebConfig(LoginInterceptor loginInterceptor) {
        this.loginInterceptor = loginInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/", "/index.html",
                        "/login.html", "/register.html",
                        "/css/**", "/js/**", "/images/**", "/favicon.ico",
                        "/api/auth/login", "/api/auth/register"
                );
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 静态资源目录（HTML、CSS、JS、图片）
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/");
    }
}
