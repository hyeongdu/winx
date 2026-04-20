package com.lge.winx.config.datasource;

import java.util.HashMap;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.orm.jpa.EntityManagerFactoryBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@Configuration
@EnableTransactionManagement
@EnableJpaRepositories(
        basePackages = {
                "com.lge.winx.account",
                "com.lge.winx.common",
                "com.lge.winx.biz",
                "com.lge.winx.content",
                "com.lge.winx.shared",
                "com.lge.winx.entity",
                "com.lge.winx.fx",
                "com.lge.winx.attachment",
                "com.lge.winx.iam"
        },
        entityManagerFactoryRef = "primaryEntityManagerFactory",
        transactionManagerRef = "primaryTransactionManager"
)
@EntityScan(basePackages = {
        "com.lge.winx.account",
        "com.lge.winx.common",
        "com.lge.winx.biz",
        "com.lge.winx.content",
        "com.lge.winx.shared",
        "com.lge.winx.entity",
        "com.lge.winx.fx",
        "com.lge.winx.attachment",
        "com.lge.winx.iam"
})
public class PrimaryDataSourceConfig {

    @Bean
    @Primary
    @ConfigurationProperties("spring.datasource.primary")
    public DataSourceProperties primaryDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    @Primary
    public DataSource primaryDataSource(
            @Qualifier("primaryDataSourceProperties") DataSourceProperties properties) {
        return properties.initializeDataSourceBuilder().build();
    }

    @Bean
    @Primary
    public LocalContainerEntityManagerFactoryBean primaryEntityManagerFactory(
            EntityManagerFactoryBuilder builder,
            @Qualifier("primaryDataSource") DataSource dataSource) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("hibernate.physical_naming_strategy",
                "org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl");
        properties.put("hibernate.globally_quoted_identifiers", true);

        return builder
                .dataSource(dataSource)
                .packages(
                        "com.lge.winx.entity",
                        "com.lge.winx.account",
                        "com.lge.winx.biz",
                        "com.lge.winx.content",
                        "com.lge.winx.common",
                        "com.lge.winx.shared",
                        "com.lge.winx.fx",
                        "com.lge.winx.attachment",
                        "com.lge.winx.iam"
                )
                .properties(properties)
                .persistenceUnit("primary")
                .build();
    }

    @Bean
    @Primary
    public PlatformTransactionManager primaryTransactionManager(
            @Qualifier("primaryEntityManagerFactory") LocalContainerEntityManagerFactoryBean emf) {
        return new JpaTransactionManager(emf.getObject());
    }
}
