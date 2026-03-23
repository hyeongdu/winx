package com.lge.winx.biz.measure.nodemeasure.application;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.port.*;
import com.lge.winx.biz.measure.measureLog.application.component.PotentialHistoryRecorder;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.mockito.Mockito;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PotentialExecutionSaveServiceTest {

        @Mock
        private MeasurePotentialQueryPort measurePotentialQueryPort;

        @Mock
        private MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;

        @Mock
        private MeasurePotentialDetailCommandPort measurePotentialDetailCommandPort;

        @Mock
        private NodeMeasureQueryPort nodeMeasureQueryPort;

        @Mock
        private PotentialHistoryRecorder potentialHistoryRecorder;

        @InjectMocks
        private PotentialExecutionSaveService potentialExecutionSaveService;

        @Captor
        private ArgumentCaptor<MeasurePotentialDetail> detailArgumentCaptor;

        @Captor
        private ArgumentCaptor<MeasurePotential> potentialArgumentCaptor;

        private MockedStatic<ContextInfoUtil> mockContextInfoUtil;
        private MockedStatic<AppClock> mockAppClock;
        private LocalDateTime mockNow;

        @BeforeEach
        void setUp() {
                mockContextInfoUtil = mockStatic(ContextInfoUtil.class);
                mockContextInfoUtil.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("user1");

                mockNow = LocalDateTime.of(2024, 1, 1, 12, 0);
                mockAppClock = mockStatic(AppClock.class);
                mockAppClock.when(AppClock::nowDateTime).thenReturn(mockNow);

                when(potentialHistoryRecorder.openVersion(anyLong()))
                                .thenReturn(0);
        }

        @AfterEach
        void tearDown() {
                mockContextInfoUtil.close();
                mockAppClock.close();
        }

        @Test
        @DisplayName("신규 Potential을 생성하고 History를 저장한다 (null과 비교 시 isChanged true)")
        void createPotential_savesAndCreatesHistory() {
                // given
                Long nodeMeasureId = 1L;
                SavePotentialExecutionRequest request = new SavePotentialExecutionRequest();
                request.setNodeMeasureId(nodeMeasureId);

                SavePotentialExecutionItemRequest itemReq = new SavePotentialExecutionItemRequest();
                // ID가 null이면 신규 생성
                itemReq.setYear(2024);
                itemReq.setMeasureAccountCode("ACC-1");
                itemReq.setMeasureAccountName("Account 1");
                itemReq.setAmountJan(BigDecimal.valueOf(100)); // 신규 등록
                itemReq.setTotalAmount(BigDecimal.valueOf(100));

                request.setPotentials(List.of(itemReq));

                MeasurePotential savedPotential = new MeasurePotential();
                savedPotential.setId(100L);
                savedPotential.setTrackingId(1);
                when(measurePotentialQueryPort.save(any(MeasurePotential.class))).thenReturn(savedPotential);
                when(measurePotentialQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId))
                                .thenReturn(Optional.of(5));

                NodeMeasure measure = new NodeMeasure();
                measure.setId(nodeMeasureId);
                measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                when(nodeMeasureQueryPort.findById(nodeMeasureId)).thenReturn(Optional.of(measure));

                MeasurePotentialDetail savedDetail = new MeasurePotentialDetail();
                savedDetail.setId(200L);
                when(measurePotentialDetailCommandPort.save(any(MeasurePotentialDetail.class))).thenReturn(savedDetail);

                // when
                potentialExecutionSaveService.savePotentials(request);

                // then
                // 2. History & Log Usecase 호출 검사
                verify(potentialHistoryRecorder).recordFromRequest(
                                eq(0),
                                any(),
                                any(),
                                any(SavePotentialExecutionItemRequest.class),
                                any(),
                                any(),
                                any(),
                                eq(true));
        }

        @Test
        @DisplayName("기존 Potential의 실적을 업데이트하고 History 버전을 올려 병합 저장한다")
        void updatePotential_savesAndCreatesHistoryWithIncreasedVersion() {
                // given
                Long nodeMeasureId = 1L;
                SavePotentialExecutionRequest request = new SavePotentialExecutionRequest();
                request.setNodeMeasureId(nodeMeasureId);

                SavePotentialExecutionItemRequest itemReq = new SavePotentialExecutionItemRequest();
                itemReq.setId(10L);
                itemReq.setDetailId(20L); // Detail ID 기준 변경점 체크
                itemReq.setYear(2024);
                itemReq.setMeasureAccountCode("A00001");
                itemReq.setAmountJan(BigDecimal.valueOf(200)); // 100 -> 200 (변경됨)
                itemReq.setAmountFeb(BigDecimal.valueOf(50)); // 50 -> 50 (변경 안됨)
                itemReq.setTotalAmount(BigDecimal.valueOf(250)); // 150 -> 250 (변경됨)
                request.setPotentials(List.of(itemReq));

                MeasurePotential originalPotential = new MeasurePotential();
                originalPotential.setId(10L);
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                .thenReturn(List.of(originalPotential));

                NodeMeasure measure = new NodeMeasure();
                measure.setId(nodeMeasureId);
                measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                when(nodeMeasureQueryPort.findById(nodeMeasureId)).thenReturn(Optional.of(measure));

                MeasurePotentialDetail originalDetail = new MeasurePotentialDetail();
                originalDetail.setId(20L);
                originalDetail.setYear(2024);
                originalDetail.setAmountJan(BigDecimal.valueOf(100));
                originalDetail.setAmountFeb(BigDecimal.valueOf(50));
                originalDetail.setTotalAmount(BigDecimal.valueOf(150));
                when(measurePotentialDetailQueryPort.findByMeasurePotentialId(10L))
                                .thenReturn(List.of(originalDetail));

                // when
                potentialExecutionSaveService.savePotentials(request);

                // then
                // 2. History & Log Usecase 호출 검사
                verify(potentialHistoryRecorder).recordFromRequest(
                                eq(0),
                                any(),
                                any(),
                                any(SavePotentialExecutionItemRequest.class),
                                any(),
                                any(),
                                any(),
                                eq(false));
        }

        // ── soft-delete 테스트 ────────────────────────────────────────────────────

        @Test
        @DisplayName("요청에 포함되지 않은 기존 Potential은 isActive=false로 soft-delete되고 삭제 이력이 기록된다")
        void savePotentials_notIncludedPotential_isDeactivated() {
                // given - 기존 Potential 2개, 요청에는 id=10만 포함
                Long nodeMeasureId = 1L;

                NodeMeasure measure = new NodeMeasure();
                measure.setId(nodeMeasureId);
                measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                when(nodeMeasureQueryPort.findById(nodeMeasureId)).thenReturn(Optional.of(measure));

                MeasurePotential potential1 = new MeasurePotential();
                potential1.setId(10L);
                MeasurePotential potential2 = new MeasurePotential();
                potential2.setId(20L);
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                .thenReturn(List.of(potential1, potential2));

                // potential1 UPDATE
                MeasurePotentialDetail detail1 = new MeasurePotentialDetail();
                detail1.setId(100L);
                detail1.setMeasurePotentialId(10L);
                when(measurePotentialDetailQueryPort.findByMeasurePotentialId(10L))
                                .thenReturn(List.of(detail1));

                // potential2 soft-delete 시 배치 조회
                MeasurePotentialDetail detail2 = new MeasurePotentialDetail();
                detail2.setId(200L);
                detail2.setMeasurePotentialId(20L);
                when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(20L)))
                                .thenReturn(List.of(detail2));

                when(measurePotentialQueryPort.save(any(MeasurePotential.class)))
                                .thenAnswer(inv -> inv.getArgument(0));

                SavePotentialExecutionItemRequest item = new SavePotentialExecutionItemRequest();
                item.setId(10L);
                item.setDetailId(100L);
                item.setMeasureAccountCode("ACC-1");

                SavePotentialExecutionRequest request = new SavePotentialExecutionRequest();
                request.setNodeMeasureId(nodeMeasureId);
                request.setPotentials(List.of(item));

                // when
                potentialExecutionSaveService.savePotentials(request);

                // then - potential2 isActive=false로 저장
                ArgumentCaptor<MeasurePotential> captor = ArgumentCaptor.forClass(MeasurePotential.class);
                verify(measurePotentialQueryPort).save(captor.capture());
                MeasurePotential deactivated = captor.getValue();
                assertThat(deactivated.getId()).isEqualTo(20L);
                assertThat(deactivated.getIsActive()).isFalse();
                assertThat(deactivated.getUpdId()).isEqualTo("user1");
                assertThat(deactivated.getUpdDtm()).isEqualTo(mockNow);

                // then - potential2에 대해 삭제 이력 1번 호출 (detail 리스트 전달)
                verify(potentialHistoryRecorder, times(1)).recordDeletion(
                                eq(0), Mockito.eq(potential2), Mockito.eq(List.of(detail2)), Mockito.eq(measure),
                                Mockito.eq("user1"), Mockito.eq(mockNow));
                // potential1은 삭제 이력 없음
                verify(potentialHistoryRecorder, never()).recordDeletion(
                                anyInt(), Mockito.eq(potential1), any(), any(), any(), any());
        }

        @Test
        @DisplayName("요청이 신규 INSERT만 있을 때 기존 모든 Potential은 soft-delete된다")
        void savePotentials_onlyNewInsert_allExistingPotentialsDeactivated() {
                // given - 기존 Potential 1개, 요청은 id=null인 신규만
                Long nodeMeasureId = 1L;

                NodeMeasure measure = new NodeMeasure();
                measure.setId(nodeMeasureId);
                measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                when(nodeMeasureQueryPort.findById(nodeMeasureId)).thenReturn(Optional.of(measure));

                MeasurePotential existingPotential = new MeasurePotential();
                existingPotential.setId(10L);
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                .thenReturn(List.of(existingPotential));

                MeasurePotentialDetail lastDetail = new MeasurePotentialDetail();
                lastDetail.setId(100L);
                lastDetail.setMeasurePotentialId(10L);
                when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(10L)))
                                .thenReturn(List.of(lastDetail));

                MeasurePotential savedPotential = new MeasurePotential();
                savedPotential.setId(99L);
                when(measurePotentialQueryPort.save(any(MeasurePotential.class)))
                                .thenAnswer(inv -> {
                                        MeasurePotential p = inv.getArgument(0);
                                        if (p.getId() == null) return savedPotential; // INSERT
                                        return p; // soft-delete
                                });
                when(measurePotentialQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId))
                                .thenReturn(Optional.empty());

                MeasurePotentialDetail savedDetail = new MeasurePotentialDetail();
                savedDetail.setId(200L);
                when(measurePotentialDetailCommandPort.save(any())).thenReturn(savedDetail);

                SavePotentialExecutionItemRequest newItem = new SavePotentialExecutionItemRequest();
                newItem.setMeasureAccountCode("ACC-NEW");
                newItem.setMeasureAccountName("New Account");

                SavePotentialExecutionRequest request = new SavePotentialExecutionRequest();
                request.setNodeMeasureId(nodeMeasureId);
                request.setPotentials(List.of(newItem));

                // when
                potentialExecutionSaveService.savePotentials(request);

                // then - 기존 potential soft-delete (detail 리스트 전달)
                verify(potentialHistoryRecorder, times(1)).recordDeletion(
                                eq(0), Mockito.eq(existingPotential), Mockito.eq(List.of(lastDetail)), Mockito.eq(measure),
                                Mockito.eq("user1"), Mockito.eq(mockNow));
        }

        @Test
        @DisplayName("요청에 모든 기존 Potential이 포함되면 soft-delete는 발생하지 않는다")
        void savePotentials_allPotentialsIncluded_noDeactivation() {
                // given - 기존 Potential 2개, 요청에 2개 모두 포함
                Long nodeMeasureId = 1L;

                NodeMeasure measure = new NodeMeasure();
                measure.setId(nodeMeasureId);
                measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                when(nodeMeasureQueryPort.findById(nodeMeasureId)).thenReturn(Optional.of(measure));

                MeasurePotential potential1 = new MeasurePotential();
                potential1.setId(10L);
                MeasurePotential potential2 = new MeasurePotential();
                potential2.setId(20L);
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                .thenReturn(List.of(potential1, potential2));

                MeasurePotentialDetail detail1 = new MeasurePotentialDetail();
                detail1.setId(100L);
                MeasurePotentialDetail detail2 = new MeasurePotentialDetail();
                detail2.setId(200L);
                when(measurePotentialDetailQueryPort.findByMeasurePotentialId(10L))
                                .thenReturn(List.of(detail1));
                when(measurePotentialDetailQueryPort.findByMeasurePotentialId(20L))
                                .thenReturn(List.of(detail2));

                SavePotentialExecutionItemRequest item1 = new SavePotentialExecutionItemRequest();
                item1.setId(10L);
                item1.setDetailId(100L);
                item1.setMeasureAccountCode("ACC-1");
                SavePotentialExecutionItemRequest item2 = new SavePotentialExecutionItemRequest();
                item2.setId(20L);
                item2.setDetailId(200L);
                item2.setMeasureAccountCode("ACC-2");

                SavePotentialExecutionRequest request = new SavePotentialExecutionRequest();
                request.setNodeMeasureId(nodeMeasureId);
                request.setPotentials(List.of(item1, item2));

                // when
                potentialExecutionSaveService.savePotentials(request);

                // then - soft-delete 없음
                verify(measurePotentialQueryPort, never()).save(any());
                verify(potentialHistoryRecorder, never()).recordDeletion(
                                anyInt(), any(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("soft-delete 대상 Potential에 Detail이 여러 개면 모든 Detail이 이력에 전달된다")
        void savePotentials_multipleDetailsPerPotential_allDetailsPassedToHistory() {
                // given - 기존 Potential 1개(삭제 대상), detail 2개 (연도별)
                Long nodeMeasureId = 1L;

                NodeMeasure measure = new NodeMeasure();
                measure.setId(nodeMeasureId);
                measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                when(nodeMeasureQueryPort.findById(nodeMeasureId)).thenReturn(Optional.of(measure));

                MeasurePotential deletedPotential = new MeasurePotential();
                deletedPotential.setId(10L);
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                .thenReturn(List.of(deletedPotential));

                // detail 2개 (2024년, 2025년)
                MeasurePotentialDetail detail2024 = new MeasurePotentialDetail();
                detail2024.setId(100L);
                detail2024.setMeasurePotentialId(10L);
                detail2024.setYear(2024);
                MeasurePotentialDetail detail2025 = new MeasurePotentialDetail();
                detail2025.setId(101L);
                detail2025.setMeasurePotentialId(10L);
                detail2025.setYear(2025);
                when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(10L)))
                                .thenReturn(List.of(detail2024, detail2025));

                when(measurePotentialQueryPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

                // 요청은 신규 INSERT만 (기존 potential 미포함 → 삭제 대상)
                SavePotentialExecutionItemRequest newItem = new SavePotentialExecutionItemRequest();
                newItem.setMeasureAccountCode("ACC-NEW");
                newItem.setMeasureAccountName("New Account");
                when(measurePotentialQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId))
                                .thenReturn(Optional.empty());
                MeasurePotentialDetail savedDetail = new MeasurePotentialDetail();
                savedDetail.setId(200L);
                when(measurePotentialDetailCommandPort.save(any())).thenReturn(savedDetail);

                SavePotentialExecutionRequest request = new SavePotentialExecutionRequest();
                request.setNodeMeasureId(nodeMeasureId);
                request.setPotentials(List.of(newItem));

                // when
                potentialExecutionSaveService.savePotentials(request);

                // then - detail 2개가 모두 포함된 리스트로 이력 호출
                verify(potentialHistoryRecorder, times(1)).recordDeletion(
                                eq(0),
                                Mockito.eq(deletedPotential),
                                Mockito.eq(List.of(detail2024, detail2025)),
                                Mockito.eq(measure),
                                Mockito.eq("user1"),
                                Mockito.eq(mockNow));
        }

        // ── measureAccountCode 검증 테스트 ─────────────────────────────────────────

        private SavePotentialExecutionRequest requestWithAccountCode(String accountCode) {
                NodeMeasure measure = new NodeMeasure();
                measure.setId(1L);
                measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure));

                SavePotentialExecutionItemRequest item = new SavePotentialExecutionItemRequest();
                item.setMeasureAccountCode(accountCode);

                SavePotentialExecutionRequest request = new SavePotentialExecutionRequest();
                request.setNodeMeasureId(1L);
                request.setPotentials(List.of(item));
                return request;
        }

        @Test
        @DisplayName("NOT_APPLICABLE 코드는 사용할 수 없다")
        void savePotentials_notApplicableCode_throwsException() {
                SavePotentialExecutionRequest request = requestWithAccountCode(
                                MeasureAccountExcludedFromManagement.NOT_APPLICABLE.getCode());

                assertThatThrownBy(() -> potentialExecutionSaveService.savePotentials(request))
                                .isInstanceOf(CustomApiException.class)
                                .extracting(e -> ((CustomApiException) e).getErrorCode())
                                .isEqualTo(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID);
        }

        @Test
        @DisplayName("NOT_APPLICABLE_CHILD 코드는 사용할 수 없다")
        void savePotentials_notApplicableChildCode_throwsException() {
                SavePotentialExecutionRequest request = requestWithAccountCode(
                                MeasureAccountExcludedFromManagement.NOT_APPLICABLE_CHILD.getCode());

                assertThatThrownBy(() -> potentialExecutionSaveService.savePotentials(request))
                                .isInstanceOf(CustomApiException.class)
                                .extracting(e -> ((CustomApiException) e).getErrorCode())
                                .isEqualTo(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID);
        }

        @Test
        @DisplayName("OTHERS_KPIS 코드는 사용할 수 없다")
        void savePotentials_othersKpisCode_throwsException() {
                SavePotentialExecutionRequest request = requestWithAccountCode(
                                MeasureAccountExcludedFromManagement.OTHERS_KPIS.getCode());

                assertThatThrownBy(() -> potentialExecutionSaveService.savePotentials(request))
                                .isInstanceOf(CustomApiException.class)
                                .extracting(e -> ((CustomApiException) e).getErrorCode())
                                .isEqualTo(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID);
        }

        @Test
        @DisplayName("OTHERS_KPIS_CHILD 코드는 금지 목록에 없으므로 검증을 통과한다")
        void savePotentials_othersKpisChildCode_passes() {
                NodeMeasure measure = new NodeMeasure();
                measure.setId(1L);
                measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure));
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(1L)).thenReturn(List.of());

                SavePotentialExecutionItemRequest item = new SavePotentialExecutionItemRequest();
                item.setId(10L);
                item.setMeasureAccountCode(MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode());

                MeasurePotential potential = new MeasurePotential();
                potential.setId(10L);
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(1L)).thenReturn(List.of(potential));
                when(measurePotentialDetailQueryPort.findByMeasurePotentialId(10L)).thenReturn(List.of());

                SavePotentialExecutionRequest request = new SavePotentialExecutionRequest();
                request.setNodeMeasureId(1L);
                request.setPotentials(List.of(item));

                // 예외 없이 정상 실행
                potentialExecutionSaveService.savePotentials(request);
        }
}
