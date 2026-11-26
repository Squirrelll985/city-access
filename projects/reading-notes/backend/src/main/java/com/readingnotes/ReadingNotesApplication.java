package com.readingnotes;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * 读书笔记管理系统 - 启动类。
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@MapperScan("com.readingnotes.mapper")
public class ReadingNotesApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReadingNotesApplication.class, args);
    }
}
