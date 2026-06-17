package com.example.evaluatoroptimizer.config;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import com.zaxxer.hikari.HikariDataSource;
import org.apache.ibatis.logging.stdout.StdOutImpl;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import javax.sql.DataSource;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.config
 * @Project：SpringAiGraph
 * @name：ClickHouseDataSourceConfig
 * @Date：2026/6/16 14:37
 * @Filename：ClickHouseDataSourceConfig
 * @Description:
 * @Version: 1.0
 */
@Configuration
@MapperScan(basePackages = "com.example.evaluatoroptimizer.ckMapper", sqlSessionFactoryRef = "ckSqlSessionFactory")
public class ClickHouseDataSourceConfig {
    @Bean("ckDataSource")
    @ConfigurationProperties("spring.datasource.clickhouse")
    public DataSource ckDataSource() {
        return new HikariDataSource();
    }

    @Bean("ckSqlSessionFactory")
    public MybatisSqlSessionFactoryBean ckSqlSessionFactory(@Qualifier("ckDataSource") DataSource dataSource) throws Exception {
        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        // 单独存放CK的XML
        factory.setMapperLocations(new PathMatchingResourcePatternResolver()
                .getResources("classpath:ckMapper/*.xml"));

        // 手动配置 MybatisConfiguration（自定义 SqlSessionFactory 不会继承 application.yml 全局配置）
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.setMapUnderscoreToCamelCase(true);       // 下划线转驼峰
        configuration.setLogImpl(StdOutImpl.class);            // 打印SQL日志
        factory.setConfiguration(configuration);

        return factory;
    }
}
