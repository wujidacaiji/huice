package com.huice.study;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot 应用入口。@SpringBootApplication 启动内嵌 Tomcat 并扫描组件。
 */
@SpringBootApplication
@MapperScan({"com.huice.study.infrastructure.mapper"}) // 扫描 Mapper 接口，Spring 为它们创建代理对象执行 SQL
public class StudyApplication {
    public static void main(String[] args) {
        SpringApplication.run(StudyApplication.class, args);
    }
}
