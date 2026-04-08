package com.lge.winx.biz.measure.coststructure.persistence.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest.DisplayType;
import com.lge.winx.biz.measure.coststructure.domain.CostStructureMeasureData;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialDetailRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialPlanDetailRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialPlanRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureJpaRepository;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("local")
@Transactional
@DisplayName("CostStructureQuerydslRepository 통합 테스트")
class CostStructureQuerydslRepositoryIntegrationTest {

    @Autowired
    private CostStructureQuerydslRepository repository;

    @Autowired
    private NodeMeasureJpaRepository nodeMeasureJpaRepository;

    @Autowired
    private MeasurePotentialPlanRepository planRepository;

    @Autowired
    private MeasurePotentialPlanDetailRepository planDetailRepository;

    @Autowired
    private MeasurePotentialRepository potentialRepository;

    @Autowired
    private MeasurePotentialDetailRepository potentialDetailRepository;

    @PersistenceContext
    private EntityManager entityManager;

    // 기존 데이터와 충돌을 피하기 위해 테스트 전용 businessId / initiativeId 사용
    private static final Long TEST_BUSINESS_ID = 999_999_888L;
    private static final Long TEST_INITIATIVE_ID = 999_999_888L;
    private static final Integer TEST_YEAR = 2025;

    @BeforeEach
    void disableForeignKeyChecks() {
        // MariaDB FK 제약조건 비활성화 (NodeBusiness, NodeInitiative 부모 레코드 없이 삽입 허용)
        entityManager.createNativeQuery("SET FOREIGN_KEY_CHECKS=0").executeUpdate();
    }

    // ── 픽스처 헬퍼 ────────────────────────────────────────────────────────

    private NodeMeasure saveMeasure(String trackingId, String nodeMeasureAccountCode) {
        NodeMeasure nm = new NodeMeasure();
        nm.setNodeBusinessId(TEST_BUSINESS_ID);
        nm.setNodeInitiativeId(TEST_INITIATIVE_ID);
        nm.setTrackingId(trackingId);
        nm.setName("테스트 Measure " + trackingId);
        nm.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
        nm.setMeasureStatusCode(ComMeasureStatusCode.START.getCode());
        nm.setMeasureAccountCode(nodeMeasureAccountCode);
        nm.setIsActive(true);
        nm.setCurrencyCode("KRW");
        nm.setRegId("TEST");
        nm.setRegDtm(LocalDateTime.now());
        return nodeMeasureJpaRepository.saveAndFlush(nm);
    }

    private MeasurePotentialPlan savePlan(Long nodeMeasureId, String planAccountCode) {
        MeasurePotentialPlan plan = new MeasurePotentialPlan();
        plan.setNodeMeasureId(nodeMeasureId);
        plan.setMeasureAccountCode(planAccountCode);
        plan.setIsActive(true);
        plan.setRegId("TEST");
        plan.setRegDtm(LocalDateTime.now());
        return planRepository.saveAndFlush(plan);
    }

    private void savePlanDetail(Long planId, BigDecimal monthly) {
        MeasurePotentialPlanDetail detail = new MeasurePotentialPlanDetail();
        detail.setMeasurePotentialPlanId(planId);
        detail.setYear(TEST_YEAR);
        detail.setTotalAmount(monthly.multiply(BigDecimal.valueOf(12)));
        detail.setAmountJan(monthly);
        detail.setAmountFeb(monthly);
        detail.setAmountMar(monthly);
        detail.setAmountApr(monthly);
        detail.setAmountMay(monthly);
        detail.setAmountJun(monthly);
        detail.setAmountJul(monthly);
        detail.setAmountAug(monthly);
        detail.setAmountSep(monthly);
        detail.setAmountOct(monthly);
        detail.setAmountNov(monthly);
        detail.setAmountDec(monthly);
        detail.setRegId("TEST");
        detail.setRegDtm(LocalDateTime.now());
        planDetailRepository.saveAndFlush(detail);
    }

    private MeasurePotential savePotential(Long nodeMeasureId, String potentialAccountCode) {
        MeasurePotential potential = new MeasurePotential();
        potential.setNodeMeasureId(nodeMeasureId);
        potential.setMeasureAccountCode(potentialAccountCode);
        potential.setIsActive(true);
        potential.setRegId("TEST");
        potential.setRegDtm(LocalDateTime.now());
        return potentialRepository.saveAndFlush(potential);
    }

    private void savePotentialDetail(Long potentialId, BigDecimal monthly) {
        MeasurePotentialDetail detail = new MeasurePotentialDetail();
        detail.setMeasurePotentialId(potentialId);
        detail.setYear(TEST_YEAR);
        detail.setTotalAmount(monthly.multiply(BigDecimal.valueOf(12)));
        detail.setAmountJan(monthly);
        detail.setAmountFeb(monthly);
        detail.setAmountMar(monthly);
        detail.setAmountApr(monthly);
        detail.setAmountMay(monthly);
        detail.setAmountJun(monthly);
        detail.setAmountJul(monthly);
        detail.setAmountAug(monthly);
        detail.setAmountSep(monthly);
        detail.setAmountOct(monthly);
        detail.setAmountNov(monthly);
        detail.setAmountDec(monthly);
        detail.setRegId("TEST");
        detail.setRegDtm(LocalDateTime.now());
        potentialDetailRepository.saveAndFlush(detail);
    }

    private CostStructureSearchRequest requestOf(DisplayType displayType) {
        CostStructureSearchRequest req = new CostStructureSearchRequest();
        req.setBusinessId(TEST_BUSINESS_ID);
        req.setYear(TEST_YEAR);
        req.setDisplayType(displayType);
        return req;
    }

    private BigDecimal bd(double v) {
        return BigDecimal.valueOf(v);
    }

    // ── 1. findPlanRows ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("findPlanRows - account2Code 소스 검증")
    class FindPlanRowsTest {

        @Test
        @DisplayName("account2Code는 MeasurePotentialPlan.measureAccountCode에서 조회된다 (NodeMeasure와 다른 경우)")
        void account2Code_comesFromPlan_notFromNodeMeasure() {
            // NodeMeasure의 measureAccountCode와 Plan의 measureAccountCode를 다르게 설정
            NodeMeasure measure = saveMeasure("TRK-P-001", "NM-CODE-001");
            MeasurePotentialPlan plan = savePlan(measure.getId(), "PLAN-AC-001");
            savePlanDetail(plan.getId(), bd(100));

            List<CostStructureMeasureData> result =
                    repository.findPlanRows(requestOf(DisplayType.PLAN), null);

            List<CostStructureMeasureData> testData = result.stream()
                    .filter(d -> "TRK-P-001".equals(d.getMeasureId()))
                    .toList();

            assertThat(testData).hasSize(1);
            // NodeMeasure의 "NM-CODE-001"이 아닌 Plan의 "PLAN-AC-001"이어야 함
            assertThat(testData.get(0).getAccount2Code()).isEqualTo("PLAN-AC-001");
        }

        @Test
        @DisplayName("plan 금액이 정확하게 반환된다")
        void planAmounts_returnedCorrectly() {
            NodeMeasure measure = saveMeasure("TRK-P-002", "NM-CODE-002");
            MeasurePotentialPlan plan = savePlan(measure.getId(), "PLAN-AC-002");
            savePlanDetail(plan.getId(), bd(200));

            List<CostStructureMeasureData> result =
                    repository.findPlanRows(requestOf(DisplayType.PLAN), null);

            CostStructureMeasureData data = result.stream()
                    .filter(d -> "TRK-P-002".equals(d.getMeasureId()))
                    .findFirst()
                    .orElseThrow();

            assertThat(data.getPlanAmounts().jan()).isEqualByComparingTo(bd(200));
            assertThat(data.getPlanAmounts().total()).isEqualByComparingTo(bd(2400));
        }
    }

    // ── 2. findActFcRows ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("findActFcRows - account2Code 소스 검증")
    class FindActFcRowsTest {

        @Test
        @DisplayName("account2Code는 MeasurePotential.measureAccountCode에서 조회된다 (NodeMeasure와 다른 경우)")
        void account2Code_comesFromPotential_notFromNodeMeasure() {
            NodeMeasure measure = saveMeasure("TRK-A-001", "NM-CODE-003");
            MeasurePotential potential = savePotential(measure.getId(), "POT-AC-001");
            savePotentialDetail(potential.getId(), bd(150));

            List<CostStructureMeasureData> result =
                    repository.findActFcRows(requestOf(DisplayType.ACTFC), null);

            List<CostStructureMeasureData> testData = result.stream()
                    .filter(d -> "TRK-A-001".equals(d.getMeasureId()))
                    .toList();

            assertThat(testData).hasSize(1);
            // NodeMeasure의 "NM-CODE-003"이 아닌 Potential의 "POT-AC-001"이어야 함
            assertThat(testData.get(0).getAccount2Code()).isEqualTo("POT-AC-001");
        }

        @Test
        @DisplayName("actfc 금액이 정확하게 반환된다")
        void actfcAmounts_returnedCorrectly() {
            NodeMeasure measure = saveMeasure("TRK-A-002", "NM-CODE-004");
            MeasurePotential potential = savePotential(measure.getId(), "POT-AC-002");
            savePotentialDetail(potential.getId(), bd(300));

            List<CostStructureMeasureData> result =
                    repository.findActFcRows(requestOf(DisplayType.ACTFC), null);

            CostStructureMeasureData data = result.stream()
                    .filter(d -> "TRK-A-002".equals(d.getMeasureId()))
                    .findFirst()
                    .orElseThrow();

            assertThat(data.getActfcAmounts().jan()).isEqualByComparingTo(bd(300));
            assertThat(data.getActfcAmounts().total()).isEqualByComparingTo(bd(3600));
        }
    }

    // ── 3. findBothRows ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("findBothRows - accountCode 일치/불일치 케이스")
    class FindBothRowsTest {

        @Test
        @DisplayName("PLAN과 ACTFC의 accountCode가 같으면 하나의 row로 합산된다")
        void sameAccountCode_mergedIntoOneRow() {
            NodeMeasure measure = saveMeasure("TRK-B-001", "NM-CODE-005");
            MeasurePotentialPlan plan = savePlan(measure.getId(), "SAME-AC-001");
            savePlanDetail(plan.getId(), bd(100));
            MeasurePotential potential = savePotential(measure.getId(), "SAME-AC-001");
            savePotentialDetail(potential.getId(), bd(200));

            List<CostStructureMeasureData> result =
                    repository.findBothRows(requestOf(DisplayType.BOTH), null);

            List<CostStructureMeasureData> testData = result.stream()
                    .filter(d -> "TRK-B-001".equals(d.getMeasureId()))
                    .toList();

            // accountCode가 같으므로 하나의 row
            assertThat(testData).hasSize(1);
            assertThat(testData.get(0).getAccount2Code()).isEqualTo("SAME-AC-001");
            assertThat(testData.get(0).getPlanAmounts().jan()).isEqualByComparingTo(bd(100));
            assertThat(testData.get(0).getActfcAmounts().jan()).isEqualByComparingTo(bd(200));
        }

        @Test
        @DisplayName("PLAN과 ACTFC의 accountCode가 다르면 각각 별도 row로 분리된다")
        void differentAccountCode_splitIntoTwoRows() {
            NodeMeasure measure = saveMeasure("TRK-B-002", "NM-CODE-006");
            MeasurePotentialPlan plan = savePlan(measure.getId(), "PLAN-AC-010");
            savePlanDetail(plan.getId(), bd(100));
            MeasurePotential potential = savePotential(measure.getId(), "POT-AC-020");
            savePotentialDetail(potential.getId(), bd(200));

            List<CostStructureMeasureData> result =
                    repository.findBothRows(requestOf(DisplayType.BOTH), null);

            List<CostStructureMeasureData> testData = result.stream()
                    .filter(d -> "TRK-B-002".equals(d.getMeasureId()))
                    .toList();

            // accountCode가 다르므로 두 개의 row
            assertThat(testData).hasSize(2);

            CostStructureMeasureData planRow = testData.stream()
                    .filter(d -> "PLAN-AC-010".equals(d.getAccount2Code()))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("PLAN-AC-010 row not found"));
            assertThat(planRow.getPlanAmounts().jan()).isEqualByComparingTo(bd(100));
            assertThat(planRow.getActfcAmounts().jan()).isEqualByComparingTo(BigDecimal.ZERO);

            CostStructureMeasureData actfcRow = testData.stream()
                    .filter(d -> "POT-AC-020".equals(d.getAccount2Code()))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("POT-AC-020 row not found"));
            assertThat(actfcRow.getPlanAmounts().jan()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(actfcRow.getActfcAmounts().jan()).isEqualByComparingTo(bd(200));
        }

        @Test
        @DisplayName("PLAN만 있고 ACTFC가 없는 경우 → plan accountCode 기준 단일 row (actfc=0)")
        void planOnly_noActfc_singleRow() {
            NodeMeasure measure = saveMeasure("TRK-B-003", "NM-CODE-007");
            MeasurePotentialPlan plan = savePlan(measure.getId(), "PLAN-ONLY-AC");
            savePlanDetail(plan.getId(), bd(500));
            // potential 없음

            List<CostStructureMeasureData> result =
                    repository.findBothRows(requestOf(DisplayType.BOTH), null);

            List<CostStructureMeasureData> testData = result.stream()
                    .filter(d -> "TRK-B-003".equals(d.getMeasureId()))
                    .toList();

            assertThat(testData).hasSize(1);
            assertThat(testData.get(0).getAccount2Code()).isEqualTo("PLAN-ONLY-AC");
            assertThat(testData.get(0).getPlanAmounts().jan()).isEqualByComparingTo(bd(500));
            assertThat(testData.get(0).getActfcAmounts().jan()).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("ACTFC만 있고 PLAN이 없는 경우 → potential accountCode 기준 단일 row (plan=0)")
        void actfcOnly_noPlan_singleRow() {
            NodeMeasure measure = saveMeasure("TRK-B-004", "NM-CODE-008");
            // plan 없음
            MeasurePotential potential = savePotential(measure.getId(), "ACTFC-ONLY-AC");
            savePotentialDetail(potential.getId(), bd(400));

            List<CostStructureMeasureData> result =
                    repository.findBothRows(requestOf(DisplayType.BOTH), null);

            List<CostStructureMeasureData> testData = result.stream()
                    .filter(d -> "TRK-B-004".equals(d.getMeasureId()))
                    .toList();

            assertThat(testData).hasSize(1);
            assertThat(testData.get(0).getAccount2Code()).isEqualTo("ACTFC-ONLY-AC");
            assertThat(testData.get(0).getPlanAmounts().jan()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(testData.get(0).getActfcAmounts().jan()).isEqualByComparingTo(bd(400));
        }
    }
}
