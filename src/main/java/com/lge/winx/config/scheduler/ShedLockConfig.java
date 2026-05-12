package com.lge.winx.config.scheduler;

//import javax.sql.DataSource;
//import net.javacrumbs.shedlock.core.LockProvider;
//import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
//import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.jdbc.core.JdbcTemplate;

// @Configuration  // ShedLock 비활성화
// @EnableSchedulerLock(defaultLockAtMostFor = "5m")
public class ShedLockConfig {

//    @Bean
//    public LockProvider lockProvider(DataSource dataSource) {
//
//        System.out.println("dataSource = " + dataSource.getClass());
//        return new JdbcTemplateLockProvider(
//                JdbcTemplateLockProvider.Configuration.builder()
//                        .withJdbcTemplate(new JdbcTemplate(dataSource))
//                        .usingDbTime()
//                        .build()
//        );
//    }
}
