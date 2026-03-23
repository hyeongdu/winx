package com.lge.winx.biz.measure.nodemeasure;

import static org.assertj.core.api.Assertions.assertThat;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.application.TaskExecutionSaveService;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureTaskRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureTaskHistoryRepository;
import com.lge.winx.biz.measure.measureLog.persistence.repository.MeasureLogRepository;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("local") // 실제 로컬 DB 설정을 타도록 프로필 지정 (필요 시 "test" 등으로 변경)
@Transactional // 테스트 후 DB 롤백 보장
class TaskExecutionSaveServiceIntegrationTest {

    @Autowired
    private TaskExecutionSaveService taskExecutionSaveService;

    @Autowired
    private MeasureTaskRepository measureTaskRepository;

    @Autowired
    private MeasureTaskHistoryRepository measureTaskHistoryRepository;

    @Autowired
    private MeasureLogRepository measureLogRepository;

    @Test
    @DisplayName("실제 DB 연동: 사용자 요청 값으로 Task 저장 및 이력 확인")
    void saveTasks_integration_success() {
        // 인증 정보 모킹 (현재 세션 사용자 ID 지정)
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            // getContextMemberNoToString() 모킹
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("TEST_USER_01");

            // getContextUser() 모킹 (NPE 방지용)
            com.lge.winx.shared.contextinfo.ContextUser mockUser = Mockito
                    .mock(com.lge.winx.shared.contextinfo.ContextUser.class);
            Mockito.when(mockuser.ifUserId()).thenReturn("TEST_USER_01");
            ctx.when(ContextInfoUtil::getContextUser).thenReturn(mockUser);

            // given: 실제 DB에 존재하는 ID 매핑 (제공받은 JSON 데이터 기준)
            Long nodeMeasureId = 62L;
            Long taskId = 7L;

            // 1. 요청 Item DTO 생성
            SaveTaskExecutionItemRequest item = new SaveTaskExecutionItemRequest();
            setField(item, "id", taskId);
            setField(item, "action", "ㅁㅈㅇㅈㅁ");
            setField(item, "remarks", "ㅇㅁㅈㅇㅈㅁㅇ변경해볼게요");
            setField(item, "taskStatusCode", "01");
            setField(item, "actFcStartDate", LocalDate.of(2026, 2, 13));
            setField(item, "actFcEndDate", LocalDate.of(2026, 2, 13));

            // 2. 전체 요청 DTO 생성
            SaveTaskExecutionRequest request = new SaveTaskExecutionRequest();
            setField(request, "nodeMeasureId", nodeMeasureId);
            setField(request, "tasks", List.of(item));

            // 테스트 실행 전 검토: DB에 measure=62 및 task=7 이 실제로 존재해야 통과합니다.
            // 데이터가 없는 상태에서 돌리면 "Resource not found" 류의 예외가 발생할 수 있습니다.

            // when: 서비스 호출 (실제 DB 트랜잭션 수행)
            taskExecutionSaveService.saveTasks(request);

            // then: 실제 DB 처리 결과 검증 (MeasureTask 테이블 갱신 여부)
            MeasureTask updatedTask = measureTaskRepository.findById(taskId)
                    .orElseThrow(() -> new AssertionError("Task를 찾을 수 없습니다."));

            assertThat(updatedTask.getAction()).isEqualTo("ㅁㅈㅇㅈㅁ");
            assertThat(updatedTask.getRemarks()).isEqualTo("ㅇㅁㅈㅇㅈㅁㅇ변경해볼게요");
            assertThat(updatedTask.getTaskStatusCode()).isEqualTo("01");
            assertThat(updatedTask.getStartDate()).isEqualTo(LocalDate.of(2026, 2, 13));
            assertThat(updatedTask.getEndDate()).isEqualTo(LocalDate.of(2026, 2, 13));
            assertThat(updatedTask.getUpdId()).isEqualTo("TEST_USER_01");

            // then: 이력 및 로그 테이블에 정상적으로 쌓였는지 카운트 증가 확인 (옵션)
            long historyCount = measureTaskHistoryRepository.count();
            assertThat(historyCount).isGreaterThan(0L);

            long logCount = measureLogRepository.count();
            assertThat(logCount).isGreaterThan(0L);

            System.out.println("========== [통합 테스트 성공] 실제 DB 저장 결과 확인 완료 ==========");
        }
    }

    private void setField(Object target, String fieldName, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException("Failed to set field: " + fieldName, e);
        }
    }
}
