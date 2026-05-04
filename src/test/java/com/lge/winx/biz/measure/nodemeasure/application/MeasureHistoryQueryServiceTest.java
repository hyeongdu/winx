package com.lge.winx.biz.measure.nodemeasure.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.lookup.application.port.LookUpCodeQueryUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalHistoryQueryPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalQueryPort;
import com.lge.winx.biz.measure.measurelog.persistence.port.MeasureLogQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureHistorySearchRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.MeasureHistoryItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprovalHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLog;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskHistory;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComApprovalLogTypeCode;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.ComMeasureLogTypeCode;
import com.lge.winx.common.enums.ComPotentialChangeTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.common.enums.ComMeasureChangeTypeCode;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasureHistory;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class MeasureHistoryQueryServiceTest {

        @Mock
        private MeasureLogQueryPort measureLogQueryPort;
        @Mock
        private NodeMeasureHistoryQueryPort nodeMeasureHistoryQueryPort;
        @Mock
        private MeasureTaskHistoryQueryPort measureTaskHistoryQueryPort;
        @Mock
        private MeasurePotentialHistoryQueryPort measurePotentialHistoryQueryPort;
        @Mock
        private MeasurePotentialDetailHistoryQueryPort measurePotentialDetailHistoryQueryPort;
        @Mock
        private MeasureApprovalHistoryQueryPort measureApprovalHistoryQueryPort;
        @Mock
        private MeasureApprovalQueryPort measureApprovalQueryPort;
        @Mock
        private UserQueryPort userQueryPort;

        @Mock
        private LookUpCodeQueryUseCase lookUpCodeQueryUseCase;

        @Mock
        private NodeMeasureQueryPort nodeMeasureQueryPort;

        @Mock
        private MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

        @InjectMocks
        private MeasureHistoryQueryService measureHistoryQueryService;

        @BeforeEach
        void stubMeasureAccess() {
                NodeMeasure m = new NodeMeasure();
                m.setId(10L);
                m.setNodeBusinessId(1L);
                when(nodeMeasureQueryPort.findById(10L)).thenReturn(Optional.of(m));
                doNothing()
                                .when(measureSecurityContentAccessEnsureUseCase)
                                .ensureCurrentUserMayViewMeasureData(anyLong(), anyLong());
                when(lookUpCodeQueryUseCase.getMeasureFrequency("ko")).thenReturn(Collections.emptyList());
                when(lookUpCodeQueryUseCase.getMeasureCustomized("ko")).thenReturn(Collections.emptyList());
        }

        @Test
        @DisplayName("ApprovalHistory가 포함된 MeasureLog 조회 시 description(Level + Type)과 comment가 정상 매핑된다")
        void getMeasureHistory_withApproval_success() {
                Long logId = 1L;
                Long refHistoryId = 100L;
                Long approvalId = 200L;
                String regId = "12345";
                LocalDateTime now = LocalDateTime.now();

                // 1. MeasureLog (결재 관련 로그) 준비
                MeasureLog log = new MeasureLog();
                log.setId(logId);
                log.setNodeMeasureId(10L);
                log.setMeasureLevelCode(MeasureLevelCode.IL2.getCode()); // IL2
                log.setMeasureLogTargetCode(ComMeasureLogTargetCode.APPROVAL.getCode()); // "03"
                log.setMeasureLogTypeCode(ComMeasureLogTypeCode.LEVEL_UP_REQUEST.getCode()); // "31" (레벨상향 승인 요청)
                log.setRefHistoryId(refHistoryId);
                log.setRegId(regId);
                log.setRegDtm(now);

                Pageable pageable = PageRequest.of(0, 10);
                Page<MeasureLog> logPage = new PageImpl<>(List.of(log), pageable, 1);

                // 2. MeasureApprovalHistory 준비
                MeasureApprovalHistory approvalHistory = new MeasureApprovalHistory();
                approvalHistory.setId(refHistoryId);
                approvalHistory.setMeasureApprovalId(approvalId);
                approvalHistory.setApprovalLogTypeCode(ComApprovalLogTypeCode.REQUEST.getCode()); // "00" (요청)
                approvalHistory.setComment("승인 부탁드립니다.");

                // 3. MeasureApproval 준비
                MeasureApproval approval = new MeasureApproval();
                approval.setId(approvalId);
                approval.setMeasureLevelCode("03"); // 요청할 타겟 레벨 (IL3)

                // 4. User 준비
                User user = new User();
                user.setId(12345L);
                user.setName("테스트유저");

                // Mocks
                when(measureLogQueryPort.searchMeasureLogs(any(Long.class), any(MeasureHistorySearchRequest.class),
                                any(Pageable.class)))
                                .thenReturn(logPage);
                when(measureApprovalHistoryQueryPort.findByIdIn(anyList()))
                                .thenReturn(List.of(approvalHistory));
                when(measureApprovalQueryPort.findByIdIn(anyList()))
                                .thenReturn(List.of(approval));
                when(userQueryPort.findAllById(anyList()))
                                .thenReturn(List.of(user));

                // when
                MeasureHistorySearchRequest request = new MeasureHistorySearchRequest();
                Page<MeasureHistoryItemResponse> result = measureHistoryQueryService.getMeasureHistory(10L, request,
                                PageRequest.of(0, 10));

                // then
                assertThat(result.getContent()).hasSize(1);
                MeasureHistoryItemResponse response = result.getContent().get(0);

                // 기본 정보 매핑 검증
                assertThat(response.getLogId()).isEqualTo(logId);
                assertThat(response.getRegDtm()).isEqualTo(now);

                // MeasureLevelCode (로그에 찍힌 02 -> "IL2" 자동 변환 여부 검증)
                assertThat(response.getMeasureLevelCode()).isEqualTo(MeasureLevelCode.IL2.getGateLevelName());

                // LogTypeCode (로그에 찍힌 "31" -> "레벨상향 승인 요청" 자동 변환 여부 검증)
                assertThat(response.getHistoryTypeLabel()).isEqualTo(ComMeasureLogTypeCode.LEVEL_UP_REQUEST.getName());

                // User Name 매핑 검증
                assertThat(response.getRegName()).isEqualTo("테스트유저");

                // ** 핵심 검증: Approval 엔티티 조합 description 검증 **
                // MeasureApproval의 Level(03 -> IL3) + ApprovalHistory의 Type(00 -> 요청) = "IL3
                // 요청" 이어야 함
                assertThat(response.getDescription()).containsExactly("IL3 요청");

                // Comment 필드 동적 매핑 검증
                assertThat(response.getComment()).isEqualTo("승인 부탁드립니다.");
        }

        @Test
        @DisplayName("TaskHistory가 포함된 MeasureLog 조회 시 description에 isChanged 조건에 맞는 변경 내용이 리스트로 정상 매핑된다")
        void getMeasureHistory_withTask_success() {
                Long logId = 2L;
                Long refHistoryId = 300L;
                Long taskId = 50L;
                String regId = "12345";
                LocalDateTime now = LocalDateTime.now();

                // 1. MeasureLog
                MeasureLog log = new MeasureLog();
                log.setId(logId);
                log.setNodeMeasureId(10L);
                log.setMeasureLogTargetCode(ComMeasureLogTargetCode.TASK.getCode()); // "01"
                log.setMeasureLogTypeCode(ComMeasureLogTypeCode.TASK_UPDATE.getCode()); // "12" (태스크 수정)
                log.setRefHistoryId(refHistoryId);
                log.setRegId(regId);
                log.setRegDtm(now);

                Pageable pageable = PageRequest.of(0, 10);
                Page<MeasureLog> logPage = new PageImpl<>(List.of(log), pageable, 1);

                // 2. MeasureTaskHistory
                MeasureTaskHistory taskHistory = new MeasureTaskHistory();
                taskHistory.setId(refHistoryId);
                taskHistory.setMeasureTaskId(taskId);
                taskHistory.setVersion(3);
                taskHistory.setRemarks("테스트 비고 수정");
                taskHistory.setTaskStatusCode("02"); // 진행 중 (ComTaskStatusCode.IN_PROGRESS)
                taskHistory.setAction("변경된 태스크명");
                taskHistory.setStartDate(java.time.LocalDate.of(2025, 1, 1));

                // 변경 판단 Flag 세팅
                taskHistory.setIsChangedRemarks(true);
                taskHistory.setIsChangedTaskStatusCode(true);
                taskHistory.setIsChangedAction(true);
                taskHistory.setIsChangedStartDate(true);
                // EndDate는 변경되지 않음(false)으로 세팅
                taskHistory.setIsChangedEndDate(false);

                // 3. User
                User user = new User();
                user.setId(12345L);
                user.setName("테스트유저");

                // Mocks
                when(measureLogQueryPort.searchMeasureLogs(any(Long.class), any(MeasureHistorySearchRequest.class),
                                any(Pageable.class))).thenReturn(logPage);
                when(measureTaskHistoryQueryPort.findByIdIn(anyList()))
                                .thenReturn(List.of(taskHistory));
                when(userQueryPort.findAllById(anyList()))
                                .thenReturn(List.of(user));

                // when
                MeasureHistorySearchRequest request = new MeasureHistorySearchRequest();
                Page<MeasureHistoryItemResponse> result = measureHistoryQueryService.getMeasureHistory(10L, request,
                                PageRequest.of(0, 10));

                // then
                assertThat(result.getContent()).hasSize(1);
                MeasureHistoryItemResponse response = result.getContent().get(0);

                assertThat(response.getLogId()).isEqualTo(logId);
                assertThat(response.getHistoryTypeLabel()).isEqualTo(ComMeasureLogTypeCode.TASK_UPDATE.getName());

                // ** 핵심 검증: Task 엔티티 변경(isChanged) 조건 description List 구성 **
                List<String> descList = response.getDescription();
                assertThat(descList).hasSize(5); // 기본(Task No + Version), Action, Remarks, StartDate, StatusCode 총 5개

                assertThat(descList.get(0)).isEqualTo("Task No: 50 Version: 3");
                assertThat(descList).contains("Action: 변경된 태스크명");
                assertThat(descList).contains("Remarks: 테스트 비고 수정");
                assertThat(descList).contains("시작: 2025-01-01");
                assertThat(descList).contains("Task 상태: 진행 중");

                // isChangedEndDate가 false이므로 해당 정보는 포함되지 않아야 함
                assertThat(descList).doesNotContainAnyElementsOf(List.of("종료: "));

                // TaskHistory의 Remarks가 Comment로 올바르게 매핑되는지 검증
                assertThat(response.getComment()).isEqualTo("테스트 비고 수정");
        }

        @Test
        @DisplayName("Potential 최초등록(00) 이력 조회 시 '최초등록' 이 description에 매핑된다")
        void getMeasureHistory_withPotential_initialRegistration_success() {
                Long logId = 3L;
                Long refHistoryId = 400L;

                MeasureLog log = new MeasureLog();
                log.setId(logId);
                log.setMeasureLogTargetCode(ComMeasureLogTargetCode.POTENTIAL.getCode());
                log.setRefHistoryId(refHistoryId);

                MeasurePotentialHistory ph = new MeasurePotentialHistory();
                ph.setId(refHistoryId);

                when(measureLogQueryPort.searchMeasureLogs(any(Long.class), any(MeasureHistorySearchRequest.class),
                                any(Pageable.class)))
                                .thenReturn(new PageImpl<>(List.of(log), PageRequest.of(0, 10), 1));
                when(measurePotentialHistoryQueryPort.findByIdIn(anyList())).thenReturn(List.of(ph));

                Page<MeasureHistoryItemResponse> result = measureHistoryQueryService.getMeasureHistory(10L,
                                new MeasureHistorySearchRequest(), PageRequest.of(0, 10));

                assertThat(result.getContent()).hasSize(1);
                assertThat(result.getContent().get(0).getDescription()).containsExactly("최초등록");
        }

        @Test
        @DisplayName("Potential 수정(01) 이력 조회 시 isChanged=true인 월별 내역이 description에 매핑된다")
        void getMeasureHistory_withPotential_update_success() {
                Long logId = 4L;
                Long refHistoryId = 500L;

                MeasureLog log = new MeasureLog();
                log.setId(logId);
                log.setMeasureLogTargetCode(ComMeasureLogTargetCode.POTENTIAL.getCode());
                log.setRefHistoryId(refHistoryId);

                MeasurePotentialHistory ph = new MeasurePotentialHistory();
                ph.setId(refHistoryId);

                MeasurePotentialDetailHistory detail1 = new MeasurePotentialDetailHistory();
                detail1.setMeasurePotentialHistoryId(refHistoryId);
                detail1.setAmountJan(new java.math.BigDecimal("100.50"));
                detail1.setIsChangedJan(true);
                detail1.setAmountFeb(new java.math.BigDecimal("200.00"));
                detail1.setIsChangedFeb(false); // 변경 대상 아님
                detail1.setAmountMar(new java.math.BigDecimal("300.00"));
                detail1.setIsChangedMar(true);

                when(measureLogQueryPort.searchMeasureLogs(any(Long.class), any(MeasureHistorySearchRequest.class),
                                any(Pageable.class)))
                                .thenReturn(new PageImpl<>(List.of(log), PageRequest.of(0, 10), 1));
                when(measurePotentialHistoryQueryPort.findByIdIn(anyList())).thenReturn(List.of(ph));
                when(measurePotentialDetailHistoryQueryPort.findByMeasurePotentialHistoryIdIn(anyList()))
                                .thenReturn(List.of(detail1));

                Page<MeasureHistoryItemResponse> result = measureHistoryQueryService.getMeasureHistory(10L,
                                new MeasureHistorySearchRequest(), PageRequest.of(0, 10));

                assertThat(result.getContent()).hasSize(1);
                List<String> descList = result.getContent().get(0).getDescription();
                assertThat(descList).hasSize(2); // Jan, Mar 만 true
                assertThat(descList).contains("Jan: 100.50", "Mar: 300.00");
                assertThat(descList).doesNotContain("Feb: 200.00");
        }

        @Test
        @DisplayName("Measure(NodeMeasure) 등록(01) 이력 조회 시 '등록' 이 description에 매핑된다")
        void getMeasureHistory_withMeasure_create_success() {
                Long logId = 5L;
                Long refHistoryId = 600L;

                MeasureLog log = new MeasureLog();
                log.setId(logId);
                log.setMeasureLogTargetCode(ComMeasureLogTargetCode.MEASURE.getCode());
                log.setRefHistoryId(refHistoryId);

                NodeMeasureHistory mh = new NodeMeasureHistory();
                mh.setId(refHistoryId);
                mh.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.CREATE.getCode());

                when(measureLogQueryPort.searchMeasureLogs(any(Long.class), any(MeasureHistorySearchRequest.class),
                                any(Pageable.class)))
                                .thenReturn(new PageImpl<>(List.of(log), PageRequest.of(0, 10), 1));
                when(nodeMeasureHistoryQueryPort.findByIdIn(anyList())).thenReturn(List.of(mh));

                Page<MeasureHistoryItemResponse> result = measureHistoryQueryService.getMeasureHistory(10L,
                                new MeasureHistorySearchRequest(), PageRequest.of(0, 10));

                assertThat(result.getContent()).hasSize(1);
                assertThat(result.getContent().get(0).getDescription()).containsExactly("등록");
        }

        @Test
        @DisplayName("Measure(NodeMeasure) 수정(02 등) 이력 조회 시 변경 내역이 description에 매핑된다")
        void getMeasureHistory_withMeasure_update_success() {
                Long logId = 6L;
                Long refHistoryId = 700L;

                MeasureLog log = new MeasureLog();
                log.setId(logId);
                log.setMeasureLogTargetCode(ComMeasureLogTargetCode.MEASURE.getCode());
                log.setRefHistoryId(refHistoryId);

                NodeMeasureHistory mh = new NodeMeasureHistory();
                mh.setId(refHistoryId);
                mh.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.UPDATE_INFO.getCode());

                mh.setDescription("변경된 개요 내용");
                mh.setIsChangedDescription(true);

                mh.setMeasureLevelCode("03"); // IL3
                mh.setIsChangedMeasureLevelCode(true);

                mh.setIsChangedMeasureOwnerId(true);
                mh.setIsChangedAssumptionOfMeasure(false);

                when(measureLogQueryPort.searchMeasureLogs(any(Long.class), any(MeasureHistorySearchRequest.class),
                                any(Pageable.class)))
                                .thenReturn(new PageImpl<>(List.of(log), PageRequest.of(0, 10), 1));
                when(nodeMeasureHistoryQueryPort.findByIdIn(anyList())).thenReturn(List.of(mh));

                Page<MeasureHistoryItemResponse> result = measureHistoryQueryService.getMeasureHistory(10L,
                                new MeasureHistorySearchRequest(), PageRequest.of(0, 10));

                assertThat(result.getContent()).hasSize(1);
                List<String> descList = result.getContent().get(0).getDescription();
                assertThat(descList).contains("정보수정", "개요/목표: 변경된 개요 내용", "Level: IL3", "담당자 변경");
                // assumptionOfMeasure는 false 이므로 포함되지 않음
                assertThat(descList).doesNotContain("가정사항:");
        }
}
