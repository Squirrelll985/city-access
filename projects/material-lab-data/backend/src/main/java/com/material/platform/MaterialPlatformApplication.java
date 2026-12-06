package com.material.platform;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("com.material.platform.mapper")
@EnableScheduling
public class MaterialPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(MaterialPlatformApplication.class, args);
    }
}
