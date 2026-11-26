package hq.lastmakeup.design.springboot;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ImportResource;

/**
 * 停车场管理系统启动类。
 * 包名按作业要求：姓名首字母.lastmakeup.design.springboot。
 */
@SpringBootApplication
@MapperScan("hq.lastmakeup.design.springboot.mapper")
@ImportResource("classpath:transaction.xml")
public class ParkingSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(ParkingSystemApplication.class, args);
    }
}
