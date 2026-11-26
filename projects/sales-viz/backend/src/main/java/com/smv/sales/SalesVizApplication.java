package com.smv.sales;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 商超销售数据可视化管理系统启动类
 */
@SpringBootApplication
@MapperScan("com.smv.sales.mapper")
public class SalesVizApplication {

    public static void main(String[] args) {
        SpringApplication.run(SalesVizApplication.class, args);
        System.out.println("服务已启动，接口地址：http://localhost:8088");
    }
}
