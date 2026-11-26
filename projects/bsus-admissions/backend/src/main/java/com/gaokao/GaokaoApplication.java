package com.gaokao;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 高考志愿填报系统 - 后端启动类
 */
@SpringBootApplication
@MapperScan("com.gaokao.mapper")
public class GaokaoApplication {

    public static void main(String[] args) {
        SpringApplication.run(GaokaoApplication.class, args);
        System.out.println("""

                ====================================================
                  高考志愿填报系统 - 后端服务已启动
                  接口地址: http://localhost:8080/api
                ====================================================
                """);
    }
}
