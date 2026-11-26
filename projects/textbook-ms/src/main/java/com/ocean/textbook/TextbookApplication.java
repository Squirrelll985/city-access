package com.ocean.textbook;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 高校教材管理系统启动类
 */
@SpringBootApplication
public class TextbookApplication {

    public static void main(String[] args) {
        SpringApplication.run(TextbookApplication.class, args);
        System.out.println("高校教材管理系统已启动：http://localhost:8080/login");
    }
}
