package com.example.sims;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 学生信息管理系统 启动类
 * <p>
 * 运行本类的 main 方法即可启动项目，默认访问地址：http://localhost:8080
 */
@SpringBootApplication
@MapperScan("com.example.sims.mapper") // 扫描 MyBatis 的 Mapper 接口
public class SimsApplication {

    public static void main(String[] args) {
        SpringApplication.run(SimsApplication.class, args);
        System.out.println("\n学生信息管理系统启动成功，请访问：http://localhost:8080\n");
    }
}
