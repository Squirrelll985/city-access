package com.lab;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 智约——高校实验室设备预约与耗材管理系统 启动类
 *
 * @author 课程设计
 */
@EnableScheduling
@MapperScan("com.lab.mapper")
@SpringBootApplication
public class LabBookingApplication {

    public static void main(String[] args) {
        SpringApplication.run(LabBookingApplication.class, args);
        System.out.println("==============================================");
        System.out.println("  智约 · 实验室预约系统后端启动成功");
        System.out.println("  接口地址：http://localhost:8080/api");
        System.out.println("==============================================");
    }
}
