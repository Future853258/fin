package com.example.fin;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;


@SpringBootApplication
@ConfigurationPropertiesScan  // 扫描配置类注解@ConfigurationProperties，把那些类统统拉进 IOC 容器里
@MapperScan({"com.example.fin.mapper", "com.example.fin.agent.trace"})
public class FinApplication {
    public static void main(String[] args) {
        SpringApplication.run(FinApplication.class, args);
    }
}