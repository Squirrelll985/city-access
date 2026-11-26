package com.lab.config;

import com.lab.security.AuthInterceptor;
import com.lab.security.RoleInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.List;

/**
 * Web 相关配置：
 * 1. 跨域（前端 5173 通过 Vite 代理或直接访问 8080）
 * 2. 上传文件的静态资源映射 /upload/**
 * 3. 登录拦截器 + 角色拦截器注册
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    /** 上传根目录：application.yml 中的 file.upload-dir，默认相对工作目录的 ./upload */
    @Value("${file.upload-dir:./upload}")
    private String uploadDir;

    private final AuthInterceptor authInterceptor;
    private final RoleInterceptor roleInterceptor;

    /** 跨域配置：允许前端开发服务器携带 Authorization 头访问 */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }

    /** 把 /upload/** 映射到本地磁盘目录，上传的图片可直接通过 URL 访问 */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 相对路径按 JVM 工作目录解析，映射成可被浏览器访问的 /upload/** 地址
        String absoluteUploadDir = Paths.get(uploadDir).toAbsolutePath().normalize().toString();
        registry.addResourceHandler("/upload/**")
                .addResourceLocations("file:" + absoluteUploadDir + "/");
    }

    /** 拦截器：先校验 JWT，再校验管理员权限 */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/login", "/api/auth/register", "/error", "/upload/**")
                .order(1);

        registry.addInterceptor(roleInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/login", "/api/auth/register", "/error", "/upload/**")
                .order(2);
    }

    /**
     * 让 JSON 响应显式带 charset=UTF-8，兼容部分不按 RFC 8259 默认 UTF-8 解析的客户端
     * （例如 Windows PowerShell 5.1 的 Invoke-RestMethod）
     */
    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        for (HttpMessageConverter<?> converter : converters) {
            if (converter instanceof MappingJackson2HttpMessageConverter jacksonConverter) {
                jacksonConverter.setDefaultCharset(StandardCharsets.UTF_8);
            }
        }
    }
}
