package com.miaoqu;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 宠物猫综合服务平台 启动类
 */
@SpringBootApplication
@MapperScan("com.miaoqu.mapper")
public class PetCatApplication {

    public static void main(String[] args) {
        SpringApplication.run(PetCatApplication.class, args);
        System.out.println("==================================================");
        System.out.println("  宠物猫综合服务平台后端服务启动成功");
        System.out.println("  接口地址：http://localhost:8080/api");
        System.out.println("==================================================");
    }
}
