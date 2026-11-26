package com.labsafety.qa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
@SpringBootApplication
public class LabSafetyApplication {

    public static void main(String[] args) {
        SpringApplication.run(LabSafetyApplication.class, args);
    }
}
