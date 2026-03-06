package com.lge.winx.common.batch;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.JobLauncher;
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
 *     ├── {Domain}BatchJob.java       - Job / Step 정의 + run() 실행 메서드
 *     ├── {Domain}ItemReader.java     - 데이터 읽기
 *     ├── {Domain}ItemProcessor.java  - 데이터 가공
 *     └── {Domain}ItemWriter.java     - 데이터 쓰기
 * </pre>
 *
 * <h3>스케줄러 연동 예시</h3>
 *
 * <pre>
 * &#64;Autowired
 * GlobalBatchJob globalBatchJob;
 *
 * globalBatchJob.run("triggerName");
 * </pre>
 */
@Slf4j
@Configuration
@ConditionalOnProperty(name = "batch.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class GlobalBatchJob {

    private final JobRepository jobRepository;
    private final JobLauncher jobLauncher;

    @Qualifier("batchTransactionManager")
    private final PlatformTransactionManager transactionManager;

    /**
     * 공통 Job 빈 — Job 이름은 DB에 저장되므로 유니크해야 합니다.
     */
    @Bean
    public Job sharedJob() {
        return new JobBuilder("sharedJob", jobRepository)
                .start(sharedStep())
                .next(sharedStep2())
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
                    log.info("[Batch] GlobalBatchJob.sharedStep TEST");
                    // TODO: 비즈니스 로직 작성
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }

    /**
     * 공통 Step2 빈 (Tasklet 방식)
     *
     * <p>
     * sharedStep 이후 실행되는 두 번째 Step입니다.
     * BATCH_STEP_EXECUTION 에 독립적으로 STATUS가 기록됩니다.
     * </p>
     */
    @Bean
    public Step sharedStep2() {
        return new StepBuilder("sharedStep2", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    log.info("[Batch] GlobalBatchJob.sharedStep2 TEST");
                    // TODO: 비즈니스 로직 작성
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }

    /**
     * 배치 잡을 실행합니다.
     *
     * <p>
     * 스케줄러에서 이 메서드를 호출하세요.
     * {@code timestamp} 파라미터로 매 실행마다 새 JobInstance 를 생성합니다.
     * </p>
     *
     * @param triggerName 로그 식별용 트리거 이름 (스케줄러 메서드명 권장)
     */
    @SuppressWarnings("null")
    public void run(String triggerName) {
        try {
            JobParameters params = new JobParametersBuilder()
                    .addLong("timestamp", System.currentTimeMillis())
                    .addString("triggerName", triggerName)
                    .toJobParameters();
            jobLauncher.run(sharedJob(), params);
            log.info("[Batch] 실행 완료 (triggerName={})", triggerName);
        } catch (Exception e) {
            log.error("[Batch] 실행 실패 (triggerName={})", triggerName, e);
        }
    }
}
