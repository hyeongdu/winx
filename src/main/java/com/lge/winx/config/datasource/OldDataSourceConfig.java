package com.lge.winx.config.datasource;

import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.orm.jpa.EntityManagerFactoryBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@Configuration
@EnableTransactionManagement
@EnableJpaRepositories(
        basePackages = {
                "com.lge.winx.old"
        },
        entityManagerFactoryRef = "oldEntityManagerFactory",
        transactionManagerRef = "oldTransactionManager"
)
@EntityScan(basePackages = {
        "com.lge.winx.old"
})
public class OldDataSourceConfig {

    @Bean
    @ConfigurationProperties("spring.datasource.old")
    public DataSourceProperties oldDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    public DataSource oldDataSource(
            @Qualifier("oldDataSourceProperties") DataSourceProperties properties) {
        return properties.initializeDataSourceBuilder().build();
    }

    @Bean
    public LocalContainerEntityManagerFactoryBean oldEntityManagerFactory(
            EntityManagerFactoryBuilder builder,
            @Qualifier("oldDataSource") DataSource dataSource) {
        return builder
                .dataSource(dataSource)
                .packages("com.lge.winx.old")
                .persistenceUnit("old")
                .build();
    }

    @Bean
    public PlatformTransactionManager oldTransactionManager(
            @Qualifier("oldEntityManagerFactory") LocalContainerEntityManagerFactoryBean emf) {
        return new JpaTransactionManager(emf.getObject());
    }
}
