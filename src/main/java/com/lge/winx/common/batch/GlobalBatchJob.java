package com.lge.winx.common.batch;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * 공통 배치 허브
 *
 * <p>
 * 전사 공통으로 사용하는 배치 Job/Step 을 관리합니다.
 * 도메인 전용 배치는 각 도메인 패키지에 별도 클래스로 정의하세요.
 * </p>
 *
 * <pre>
 *   biz/{도메인}/batch/
 *     ├── {Domain}BatchJob.java       - Job / Step 정의
 *     ├── {Domain}ItemReader.java     - 데이터 읽기
 *     ├── {Domain}ItemProcessor.java  - 데이터 가공
 *     └── {Domain}ItemWriter.java     - 데이터 쓰기
 * </pre>
 *
 * <p>
 * 배치 실행 방법 (스케줄러와 연동 예시):
 * </p>
 * 
 * <pre>
 * &#64;Autowired
 * JobLauncher jobLauncher;
 * &#64;Autowired
 * Job sharedJob;
 *
 * jobLauncher.run(sharedJob, new JobParametersBuilder()
 *         .addLong("timestamp", System.currentTimeMillis())
 *         .toJobParameters());
 * </pre>
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
@ConditionalOnProperty(name = "batch.global.enabled", havingValue = "true", matchIfMissing = false // yml에 설정이 없으면 기본
                                                                                                   // 비활성
)
public class GlobalBatchJob {

    private final JobRepository jobRepository;

    @Qualifier("batchTransactionManager")
    private final PlatformTransactionManager transactionManager;

    /**
     * 공통 Job 빈 — Job 이름은 DB에 저장되므로 유니크해야 합니다.
     */
    @Bean
    public Job sharedJob() {
        return new JobBuilder("sharedJob", jobRepository)
                .start(sharedStep())
                .build();
    }

    /**
     * 공통 Step 빈 (Tasklet 방식)
     *
     * <p>
     * Chunk 기반(ItemReader → ItemProcessor → ItemWriter)으로 전환하려면
     * StepBuilder.chunk() 를 사용하세요.
     * </p>
     */
    @Bean
    public Step sharedStep() {
        return new StepBuilder("sharedStep", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    log.info("[Batch] GlobalBatchJob.sharedStep 실행");
                    // TODO: 비즈니스 로직 작성
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }
}
