package com.lge.winx.config.batch;

import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.support.JdbcTransactionManager;

import javax.sql.DataSource;

/**
 * Spring Batch 전역 설정
 *
 * <p>
 * 이 프로젝트는 {@code primaryDataSource} / {@code oldDataSource} 두 개의
 * DataSource를 사용하므로, Spring Batch 의 JobRepository 는
 * {@code primaryDataSource} 를 명시적으로 주입받아 사용합니다.
 * </p>
 *
 * <pre>
 * 권장 패키지 구조:
 *   biz/{도메인}/batch/
 *     ├── {Domain}BatchJob.java    - Job / Step 빈 정의
 *     ├── {Domain}ItemReader.java  - 데이터 읽기
 *     ├── {Domain}ItemProcessor.java - 데이터 가공
 *     └── {Domain}ItemWriter.java  - 데이터 쓰기
 * </pre>
 */
@Configuration
@EnableBatchProcessing(dataSourceRef = "primaryDataSource", transactionManagerRef = "batchTransactionManager")
public class BatchConfig {

    /**
     * Spring Batch 전용 TransactionManager
     * JPA TransactionManager(primaryTransactionManager)와 분리하여 충돌 방지
     */
    @Bean("batchTransactionManager")
    public JdbcTransactionManager batchTransactionManager(
            @Qualifier("primaryDataSource") DataSource dataSource) {
        return new JdbcTransactionManager(dataSource);
    }
}
