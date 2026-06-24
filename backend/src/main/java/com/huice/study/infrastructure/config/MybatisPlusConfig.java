package com.huice.study.infrastructure.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis Plus 插件配置，注册分页拦截器。
 */
@Configuration
public class MybatisPlusConfig {

    @Bean
    // MybatisPlusInterceptor：MyBatis Plus 的插件体系核心。
    // 插件（Interceptor）基于 MyBatis 的拦截器链实现，可以拦截 SQL 执行过程。
    // PaginationInnerInterceptor：分页插件，自动在 SQL 末尾追加 LIMIT 分页语句，
    // 并自动执行 SELECT COUNT(1) 查询总记录数（分页通常需要两个 SQL）。
    // 参考 MyBatis Plus 分页文档：https://baomidou.com/plugins/pagination/
    //
    // DbType.MYSQL：不同数据库的分页语法不同。
    //   MySQL：SELECT * FROM t LIMIT 0, 10
    //   Oracle：SELECT * FROM (SELECT ...) WHERE ROWNUM <= 10
    //   PostgreSQL：SELECT * FROM t LIMIT 10 OFFSET 0
    // MyBatis Plus 根据 DbType 自动生成对应方言的 SQL。
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
