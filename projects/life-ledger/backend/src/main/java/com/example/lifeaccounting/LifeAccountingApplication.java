package com.example.lifeaccounting;

import com.example.lifeaccounting.config.AiProperties;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@MapperScan("com.example.lifeaccounting.mapper")
@EnableConfigurationProperties(AiProperties.class)
public class LifeAccountingApplication {
    public static void main(String[] args) {
        SpringApplication.run(LifeAccountingApplication.class, args);
    }
}
