package com.lge.winx.biz.measure.nodemeasure.application;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.application.component.MeasureIntermediateAccountValidator;
import com.lge.winx.biz.measure.nodemeasure.application.component.NodeMeasurePotentialHistoryRecorder;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialUpdateSnapshotResult;
import com.lge.winx.biz.measure.potential.application.port.PotentialPlanCurrencyChangeUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;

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
        private NodeMeasurePotentialHistoryRecorder potentialHistoryRecorder;

        @Mock
        private UserBusinessRoleResolver userBusinessRoleResolver;

        @Mock
        private LookUpCodeQueryPort lookUpCodeQueryPort;

        @Mock
        private PotentialPlanCurrencyChangeUseCase potentialPlanCurrencyChangeUseCase;

        private PotentialExecutionSaveService potentialExecutionSaveService;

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

                when(lookUpCodeQueryPort.getActiveMeasureAccount(org.mockito.ArgumentMatchers.any()))
                                .thenReturn(sampleIntermediateAccounts("ACC-1", "ACC-2", "A00001"));

                MeasureIntermediateAccountValidator accountValidator =
                                new MeasureIntermediateAccountValidator(lookUpCodeQueryPort);
                potentialExecutionSaveService = new PotentialExecutionSaveService(
                                measurePotentialQueryPort,
                                measurePotentialDetailQueryPort,
                                measurePotentialDetailCommandPort,
                                nodeMeasureQueryPort,
                                potentialHistoryRecorder,
                                accountValidator,
                                userBusinessRoleResolver,
                                potentialPlanCurrencyChangeUseCase);
        }

        private static List<MeasureAccount> sampleIntermediateAccounts(String... codes) {
                return Arrays.stream(codes)
                                .map(c -> {
                                        MeasureAccount a = new MeasureAccount();
                                        a.setCode(c);
                                        a.setLevel(2);
                                        return a;
                                })
                                .toList();
        }

        @AfterEach
        void tearDown() {
                mockContextInfoUtil.close();
                mockAppClock.close();
        }

        @Test
        @DisplayName("신규 Potential을 생성하고 recordHistory가 1회 호출된다")
        void createPotential_savesAndCallsRecordHistory() {
                Long nodeMeasureId = 1L;

                NodeMeasure measure = new NodeMeasure();
                measure.setId(nodeMeasureId);
                measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                when(nodeMeasureQueryPort.findById(nodeMeasureId)).thenReturn(Optional.of(measure));

                // before 스냅샷: 아직 아무것도 없음
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                .thenReturn(List.of());
                when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(any())).thenReturn(List.of());

                MeasurePotential savedPotential = new MeasurePotential();
                savedPotential.setId(100L);
                savedPotential.setTrackingId(1);
                when(measurePotentialQueryPort.save(any(MeasurePotential.class))).thenReturn(savedPotential);
                when(measurePotentialQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId))
                                .thenReturn(Optional.of(5));

                MeasurePotentialDetail savedDetail = new MeasurePotentialDetail();
                savedDetail.setId(200L);
                when(measurePotentialDetailCommandPort.save(any(MeasurePotentialDetail.class))).thenReturn(savedDetail);

                SavePotentialExecutionItemRequest itemReq = new SavePotentialExecutionItemRequest();
                itemReq.setYear(2024);
                itemReq.setMeasureAccountCode("ACC-1");
                itemReq.setMeasureAccountName("Account 1");
                itemReq.setAmountJan(BigDecimal.valueOf(100));
                itemReq.setTotalAmount(BigDecimal.valueOf(100));

                SavePotentialExecutionRequest request = new SavePotentialExecutionRequest();
                request.setNodeMeasureId(nodeMeasureId);
                request.setPotentials(List.of(itemReq));

                potentialExecutionSaveService.savePotentials(request);

                verify(potentialHistoryRecorder, times(1)).recordHistory(
                                any(PotentialUpdateSnapshotResult.class), eq("user1"), eq(mockNow));
                assertThat(itemReq.getId()).isEqualTo(100L);
        }

        @Test
        @DisplayName("id가 null인 항목이 같은 계정이면 potential 1개에 연도별 detail만 추가한다")
        void savePotentials_twoNullIdsSameAccount_onePotentialTwoDetails() {
                Long nodeMeasureId = 1L;

                NodeMeasure measure = new NodeMeasure();
                measure.setId(nodeMeasureId);
                measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                when(nodeMeasureQueryPort.findById(nodeMeasureId)).thenReturn(Optional.of(measure));

                MeasurePotential savedPotential = new MeasurePotential();
                savedPotential.setId(100L);
                savedPotential.setTrackingId(1);
                savedPotential.setMeasureAccountCode("ACC-1");
                savedPotential.setMeasureAccountName("A");

                when(measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                .thenReturn(List.of())
                                .thenReturn(List.of(savedPotential));

                when(measurePotentialQueryPort.save(any(MeasurePotential.class))).thenReturn(savedPotential);
                when(measurePotentialQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId))
                                .thenReturn(Optional.empty());

                MeasurePotentialDetail d2024 = new MeasurePotentialDetail();
                d2024.setId(200L);
                d2024.setMeasurePotentialId(100L);
                d2024.setYear(2024);
                MeasurePotentialDetail d2025 = new MeasurePotentialDetail();
                d2025.setId(201L);
                d2025.setMeasurePotentialId(100L);
                d2025.setYear(2025);
                when(measurePotentialDetailCommandPort.save(any(MeasurePotentialDetail.class)))
                                .thenReturn(d2024, d2025);

                when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(100L)))
                                .thenReturn(List.of(d2024, d2025));
                when(measurePotentialDetailQueryPort.findByMeasurePotentialId(100L)).thenReturn(List.of(d2024));

                SavePotentialExecutionItemRequest y2024 = new SavePotentialExecutionItemRequest();
                y2024.setYear(2024);
                y2024.setMeasureAccountCode("ACC-1");
                y2024.setMeasureAccountName("A");
                SavePotentialExecutionItemRequest y2025 = new SavePotentialExecutionItemRequest();
                y2025.setYear(2025);
                y2025.setMeasureAccountCode("ACC-1");
                y2025.setMeasureAccountName("A");

                SavePotentialExecutionRequest request = new SavePotentialExecutionRequest();
                request.setNodeMeasureId(nodeMeasureId);
                request.setPotentials(List.of(y2024, y2025));

                potentialExecutionSaveService.savePotentials(request);

                verify(measurePotentialQueryPort, times(1)).save(any(MeasurePotential.class));
                verify(measurePotentialDetailCommandPort, times(2)).save(any(MeasurePotentialDetail.class));
                assertThat(y2024.getId()).isEqualTo(100L);
                assertThat(y2025.getId()).isEqualTo(100L);
                assertThat(y2024.getDetailId()).isEqualTo(200L);
                assertThat(y2025.getDetailId()).isEqualTo(201L);
        }

        @Test
        @DisplayName("기존 Potential 업데이트 후 recordHistory가 1회 호출된다")
        void updatePotential_callsRecordHistoryOnce() {
                Long nodeMeasureId = 1L;

                NodeMeasure measure = new NodeMeasure();
                measure.setId(nodeMeasureId);
                measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                when(nodeMeasureQueryPort.findById(nodeMeasureId)).thenReturn(Optional.of(measure));

                MeasurePotential originalPotential = new MeasurePotential();
                originalPotential.setId(10L);
                // before 스냅샷 + 루프용 potentialMap은 같은 첫 번째 호출에서 가져온다
                // after 스냅샷은 두 번째 호출
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                .thenReturn(List.of(originalPotential))
                                .thenReturn(List.of(originalPotential));

                MeasurePotentialDetail originalDetail = new MeasurePotentialDetail();
                originalDetail.setId(20L);
                originalDetail.setYear(2024);
                originalDetail.setAmountJan(BigDecimal.valueOf(100));
                originalDetail.setTotalAmount(BigDecimal.valueOf(100));
                when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(10L)))
                                .thenReturn(List.of(originalDetail));
                when(measurePotentialDetailQueryPort.findByMeasurePotentialId(10L))
                                .thenReturn(List.of(originalDetail));

                SavePotentialExecutionItemRequest itemReq = new SavePotentialExecutionItemRequest();
                itemReq.setId(10L);
                itemReq.setDetailId(20L);
                itemReq.setYear(2024);
                itemReq.setMeasureAccountCode("A00001");
                itemReq.setAmountJan(BigDecimal.valueOf(200));
                itemReq.setTotalAmount(BigDecimal.valueOf(200));

                SavePotentialExecutionRequest request = new SavePotentialExecutionRequest();
                request.setNodeMeasureId(nodeMeasureId);
                request.setPotentials(List.of(itemReq));

                potentialExecutionSaveService.savePotentials(request);

                verify(potentialHistoryRecorder, times(1)).recordHistory(
                                any(PotentialUpdateSnapshotResult.class), eq("user1"), eq(mockNow));
        }

        @Test
        @DisplayName("요청에 포함되지 않은 기존 Potential은 isActive=false로 soft-delete되고 recordHistory는 1회 호출된다")
        void savePotentials_notIncludedPotential_isDeactivated_recordHistoryOnce() {
                Long nodeMeasureId = 1L;

                NodeMeasure measure = new NodeMeasure();
                measure.setId(nodeMeasureId);
                measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                when(nodeMeasureQueryPort.findById(nodeMeasureId)).thenReturn(Optional.of(measure));

                MeasurePotential potential1 = new MeasurePotential();
                potential1.setId(10L);
                MeasurePotential potential2 = new MeasurePotential();
                potential2.setId(20L);

                // before 스냅샷 (1st call) → [p1, p2]
                // after 스냅샷 (2nd call) → [p1] (p2 soft-deleted)
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                .thenReturn(List.of(potential1, potential2))
                                .thenReturn(List.of(potential1));

                MeasurePotentialDetail detail1 = new MeasurePotentialDetail();
                detail1.setId(100L);
                detail1.setMeasurePotentialId(10L);
                MeasurePotentialDetail detail2 = new MeasurePotentialDetail();
                detail2.setId(200L);
                detail2.setMeasurePotentialId(20L);
                // before 스냅샷: [p1, p2] → 두 detail 모두 반환
                when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(10L, 20L)))
                                .thenReturn(List.of(detail1, detail2));
                // after 스냅샷: [p1]만
                when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(10L)))
                                .thenReturn(List.of(detail1));
                // p1 update 시 detail 조회
                when(measurePotentialDetailQueryPort.findByMeasurePotentialId(10L))
                                .thenReturn(List.of(detail1));

                when(measurePotentialQueryPort.save(any(MeasurePotential.class)))
                                .thenAnswer(inv -> inv.getArgument(0));

                SavePotentialExecutionItemRequest item = new SavePotentialExecutionItemRequest();
                item.setId(10L);
                item.setDetailId(100L);
                item.setMeasureAccountCode("ACC-1");

                SavePotentialExecutionRequest request = new SavePotentialExecutionRequest();
                request.setNodeMeasureId(nodeMeasureId);
                request.setPotentials(List.of(item));

                potentialExecutionSaveService.savePotentials(request);

                // potential2가 soft-delete되었는지 확인
                ArgumentCaptor<MeasurePotential> captor = ArgumentCaptor.forClass(MeasurePotential.class);
                verify(measurePotentialQueryPort).save(captor.capture());
                MeasurePotential deactivated = captor.getValue();
                assertThat(deactivated.getId()).isEqualTo(20L);
                assertThat(deactivated.getIsActive()).isFalse();
                assertThat(deactivated.getUpdId()).isEqualTo("user1");
                assertThat(deactivated.getUpdDtm()).isEqualTo(mockNow);

                // recordHistory 1회만 호출 (삭제 전용 이력 없음)
                verify(potentialHistoryRecorder, times(1)).recordHistory(
                                any(PotentialUpdateSnapshotResult.class), eq("user1"), eq(mockNow));
        }

        @Test
        @DisplayName("요청에 모든 기존 Potential이 포함되면 soft-delete는 발생하지 않고 데이터 변경이 없으면 recordHistory는 호출되지 않는다")
        void savePotentials_allPotentialsIncluded_noDeactivation() {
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
                detail1.setMeasurePotentialId(10L);
                MeasurePotentialDetail detail2 = new MeasurePotentialDetail();
                detail2.setId(200L);
                detail2.setMeasurePotentialId(20L);
                when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(10L, 20L)))
                                .thenReturn(List.of(detail1, detail2));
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

                potentialExecutionSaveService.savePotentials(request);

                verify(measurePotentialQueryPort, never()).save(any());
                verify(potentialHistoryRecorder, never()).recordHistory(
                                any(PotentialUpdateSnapshotResult.class), any(), any());
        }

        @Test
        @DisplayName("변경 없는 potential도 after 스냅샷에 포함된다 (전량 캡처 정책)")
        void savePotentials_unchangedPotential_isIncludedInSnapshot() {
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
                detail1.setMeasurePotentialId(10L);
                MeasurePotentialDetail detail2 = new MeasurePotentialDetail();
                detail2.setId(200L);
                detail2.setMeasurePotentialId(20L);
                when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(10L, 20L)))
                                .thenReturn(List.of(detail1, detail2));
                // potential1만 수정 요청 (potential2는 동일 값으로 요청)
                when(measurePotentialDetailQueryPort.findByMeasurePotentialId(10L))
                                .thenReturn(List.of(detail1));
                when(measurePotentialDetailQueryPort.findByMeasurePotentialId(20L))
                                .thenReturn(List.of(detail2));

                // item1 수정, item2 변경 없음
                SavePotentialExecutionItemRequest item1 = new SavePotentialExecutionItemRequest();
                item1.setId(10L);
                item1.setDetailId(100L);
                item1.setMeasureAccountCode("ACC-1");
                item1.setAmountJan(BigDecimal.valueOf(999));
                SavePotentialExecutionItemRequest item2 = new SavePotentialExecutionItemRequest();
                item2.setId(20L);
                item2.setDetailId(200L);
                item2.setMeasureAccountCode("ACC-2");

                SavePotentialExecutionRequest request = new SavePotentialExecutionRequest();
                request.setNodeMeasureId(nodeMeasureId);
                request.setPotentials(List.of(item1, item2));

                potentialExecutionSaveService.savePotentials(request);

                // after 스냅샷에 p1, p2 모두 포함되는지 확인
                ArgumentCaptor<PotentialUpdateSnapshotResult> snapshotCaptor =
                                ArgumentCaptor.forClass(PotentialUpdateSnapshotResult.class);
                verify(potentialHistoryRecorder).recordHistory(snapshotCaptor.capture(), any(), any());

                PotentialUpdateSnapshotResult snapshot = snapshotCaptor.getValue();
                assertThat(snapshot.getOldPotentialById()).containsKeys(10L, 20L);
                assertThat(snapshot.getNewPotentialById()).containsKeys(10L, 20L);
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
        @DisplayName("같은 연도에 동일 measureAccountCode가 두 줄이면 DUPLICATE")
        void savePotentials_sameCodeSameYear_throwsException() {
                NodeMeasure measure = new NodeMeasure();
                measure.setId(1L);
                measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure));

                SavePotentialExecutionItemRequest a = new SavePotentialExecutionItemRequest();
                a.setMeasureAccountCode("ACC-1");
                a.setYear(2024);
                SavePotentialExecutionItemRequest b = new SavePotentialExecutionItemRequest();
                b.setMeasureAccountCode("ACC-1");
                b.setYear(2024);

                SavePotentialExecutionRequest request = new SavePotentialExecutionRequest();
                request.setNodeMeasureId(1L);
                request.setPotentials(List.of(a, b));

                assertThatThrownBy(() -> potentialExecutionSaveService.savePotentials(request))
                                .isInstanceOf(CustomApiException.class)
                                .extracting(e -> ((CustomApiException) e).getErrorCode())
                                .isEqualTo(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_DUPLICATE);
        }

        @Test
        @DisplayName("lookup에 없는 중계정 코드는 거부된다")
        void savePotentials_unknownIntermediateCode_throwsException() {
                NodeMeasure measure = new NodeMeasure();
                measure.setId(1L);
                measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure));

                SavePotentialExecutionItemRequest item = new SavePotentialExecutionItemRequest();
                item.setMeasureAccountCode("UNKNOWN-CODE");

                SavePotentialExecutionRequest request = new SavePotentialExecutionRequest();
                request.setNodeMeasureId(1L);
                request.setPotentials(List.of(item));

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

                MeasurePotential potential = new MeasurePotential();
                potential.setId(10L);
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(1L))
                                .thenReturn(List.of(potential))
                                .thenReturn(List.of(potential));
                when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(10L)))
                                .thenReturn(List.of())
                                .thenReturn(List.of());
                when(measurePotentialDetailQueryPort.findByMeasurePotentialId(10L)).thenReturn(List.of());

                MeasurePotentialDetail inserted = new MeasurePotentialDetail();
                inserted.setId(300L);
                inserted.setMeasurePotentialId(10L);
                when(measurePotentialDetailCommandPort.save(any(MeasurePotentialDetail.class))).thenReturn(inserted);

                SavePotentialExecutionItemRequest item = new SavePotentialExecutionItemRequest();
                item.setId(10L);
                item.setYear(2024);
                item.setMeasureAccountCode(MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode());
                item.setMeasureAccountName("child");

                SavePotentialExecutionRequest request = new SavePotentialExecutionRequest();
                request.setNodeMeasureId(1L);
                request.setPotentials(List.of(item));

                potentialExecutionSaveService.savePotentials(request);

                verify(measurePotentialDetailCommandPort, times(1)).save(any(MeasurePotentialDetail.class));
        }
}
