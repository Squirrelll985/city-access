package com.campus.community;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.campus.community.mapper")
public class CampusCommunityApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusCommunityApplication.class, args);
    }
}
