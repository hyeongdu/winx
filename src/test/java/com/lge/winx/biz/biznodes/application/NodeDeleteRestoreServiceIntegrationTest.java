package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.application.dto.NodeDeleteCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeRestoreCommand;
import com.lge.winx.biz.biznodes.application.port.NodeDeleteUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeRestoreUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistory;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.repository.NodeDeleteHistoryDetailRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeDeleteHistoryRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeInitiativeRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeProjectRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeWorkstreamRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("local")
@Transactional

class NodeDeleteRestoreServiceIntegrationTest {

    private static final Long USER_ID = 2L;
    private static final Long BUSINESS_ID = 1L;

    @Autowired
    private NodeDeleteUseCase nodeDeleteUseCase;

    @Autowired
    private NodeRestoreUseCase nodeRestoreUseCase;

    @Autowired
    private NodeInitiativeRepository nodeInitiativeRepository;

    @Autowired
    private NodeMeasureRepository nodeMeasureRepository;

    @Autowired
    private NodeWorkstreamRepository nodeWorkstreamRepository;

    @Autowired
    private NodeProjectRepository nodeProjectRepository;

    @Autowired
    private NodeDeleteHistoryRepository nodeDeleteHistoryRepository;

    @Autowired
    private NodeDeleteHistoryDetailRepository nodeDeleteHistoryDetailRepository;

    @Autowired
    private EntityManager entityManager;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Local DB delete/restore initiative without active measure")
    void deleteRestoreInitiative_localDb() {
        setAuthentication(USER_ID);

        Optional<NodeInitiative> target = findInitiativeWithoutActiveMeasure(BUSINESS_ID);
        Assumptions.assumeTrue(target.isPresent(), "No initiative without active measure found.");

        Long initiativeId = target.get().getId();
        Long beforeHistoryId = latestHistoryId().orElse(0L);

        NodeDeleteCommand deleteCommand = new NodeDeleteCommand(
                NodeType.INITIATIVE,
                initiativeId,
                BUSINESS_ID
        );
        nodeDeleteUseCase.delete(deleteCommand);

        Long afterHistoryId = latestHistoryId()
                .filter(id -> id > beforeHistoryId)
                .orElseThrow();

        NodeRestoreCommand restoreCommand = new NodeRestoreCommand(
                BUSINESS_ID,
                List.of(afterHistoryId)
        );
        nodeRestoreUseCase.restore(restoreCommand);

        System.out.println("[NodeDeleteRestoreTest] delete/restore initiativeId=" + initiativeId
                + ", historyId=" + afterHistoryId);
    }

    // [테스트 목적]
    // 1) Local DB에서 삭제/복구 정책(Measure → Workstream 단계 삭제, 복구는 선택 노드 + 상위 경로만)을 검증한다.
    // 2) delete/restore 히스토리/디테일 건수와 활성화 결과를 단계별로 확인한다.
    //
    // [필수 DB 조건 - 엄격한 finder 기준]
    // - businessId = 1 인 workstream 1개 이상
    // - 해당 workstream은 is_active = true
    // - 해당 workstream 하위에 project가 존재하지 않아야 함 (프로젝트가 있으면 제외)
    // - 해당 workstream 하위에 initiative가 2개 이상 존재해야 함
    // - 그 2개의 initiative 각각에 is_active = true 인 measure가 최소 1개씩 존재해야 함
    //
    // [테스트 시나리오 요약]
    // 1) M1 삭제 → 히스토리/디테일 1건 생성
    // 2) M2 삭제 → 히스토리/디테일 1건 생성
    // 3) W1 삭제 → W1/I1/I2 비활성화 + 디테일 3건 생성 (measure는 포함 안 됨)
    // 4) M1 복구 → W1/I1/M1 활성화 (I2/M2는 그대로)
    // 5) M2 복구 → I2/M2 활성화 (W1은 이미 활성)
    // 6) W1 복구 → 이미 활성인 경우에도 idempotent하게 성공
    @Test
    @DisplayName("Local DB delete measures then delete workstream and restore each history")
    void deleteMeasuresThenWorkstream_restoreEachHistory_localDb() {
        setAuthentication(USER_ID);

        WorkstreamFixture fixture = findWorkstreamWithTwoInitiativesAndActiveMeasures();
        Assumptions.assumeTrue(fixture != null, "No suitable workstream/initiatives/measure found.");

        Long beforeHistoryId = latestHistoryId().orElse(0L);

        // delete M1
        nodeDeleteUseCase.delete(new NodeDeleteCommand(NodeType.MEASURE, fixture.measureId1, BUSINESS_ID));
        Long historyIdM1 = latestHistoryId()
                .filter(id -> id > beforeHistoryId)
                .orElseThrow();

        // delete M2
        nodeDeleteUseCase.delete(new NodeDeleteCommand(NodeType.MEASURE, fixture.measureId2, BUSINESS_ID));
        Long historyIdM2 = latestHistoryId()
                .filter(id -> id > historyIdM1)
                .orElseThrow();

        // delete W1
        nodeDeleteUseCase.delete(new NodeDeleteCommand(NodeType.WORKSTREAM, fixture.workstreamId, BUSINESS_ID));
        Long historyIdW1 = latestHistoryId()
                .filter(id -> id > historyIdM2)
                .orElseThrow();

        long detailsM1 = nodeDeleteHistoryDetailRepository.countByNodeDeleteHistoryId(historyIdM1);
        long detailsM2 = nodeDeleteHistoryDetailRepository.countByNodeDeleteHistoryId(historyIdM2);
        long detailsW1 = nodeDeleteHistoryDetailRepository.countByNodeDeleteHistoryId(historyIdW1);

        // expected: M1(1) + M2(1) + W1(1 + I1 + I2) = 5
        System.out.println("[NodeDeleteRestoreTest] history detail counts: m1=" + detailsM1
                + ", m2=" + detailsM2 + ", w1=" + detailsW1);
        Assertions.assertEquals(1L, detailsM1);
        Assertions.assertEquals(1L, detailsM2);
        Assertions.assertEquals(3L, detailsW1);

        // restore M1 history
        int activeBeforeM1 = countActiveStates(fixture);
        nodeRestoreUseCase.restore(new NodeRestoreCommand(BUSINESS_ID, List.of(historyIdM1)));
        entityManager.flush();
        entityManager.clear();

        NodeWorkstream w1AfterM1 = nodeWorkstreamRepository.findById(fixture.workstreamId).orElseThrow();
        NodeInitiative i1AfterM1 = nodeInitiativeRepository.findById(fixture.initiativeId1).orElseThrow();
        boolean m1Active = nodeMeasureRepository.findById(fixture.measureId1).orElseThrow().getIsActive();
        System.out.println("[NodeDeleteRestoreTest] after restore M1: w1=" + w1AfterM1.getIsActive()
                + ", i1=" + i1AfterM1.getIsActive() + ", m1=" + m1Active);
        int activeAfterM1 = countActiveStates(fixture);
        System.out.println("[NodeDeleteRestoreTest] restored count after M1: "
                + (activeAfterM1 - activeBeforeM1));
        Assertions.assertTrue(Boolean.TRUE.equals(w1AfterM1.getIsActive()));
        Assertions.assertTrue(Boolean.TRUE.equals(i1AfterM1.getIsActive()));
        Assertions.assertTrue(m1Active);

        // restore M2 history
        int activeBeforeM2 = countActiveStates(fixture);
        nodeRestoreUseCase.restore(new NodeRestoreCommand(BUSINESS_ID, List.of(historyIdM2)));
        entityManager.flush();
        entityManager.clear();

        NodeInitiative i2AfterM2 = nodeInitiativeRepository.findById(fixture.initiativeId2).orElseThrow();
        boolean m2Active = nodeMeasureRepository.findById(fixture.measureId2).orElseThrow().getIsActive();
        System.out.println("[NodeDeleteRestoreTest] after restore M2: i2=" + i2AfterM2.getIsActive()
                + ", m2=" + m2Active);
        int activeAfterM2 = countActiveStates(fixture);
        System.out.println("[NodeDeleteRestoreTest] restored count after M2: "
                + (activeAfterM2 - activeBeforeM2));
        Assertions.assertTrue(Boolean.TRUE.equals(i2AfterM2.getIsActive()));
        Assertions.assertTrue(m2Active);

        // restore W1 history (should be idempotent)
        int activeBeforeW1 = countActiveStates(fixture);
        nodeRestoreUseCase.restore(new NodeRestoreCommand(BUSINESS_ID, List.of(historyIdW1)));
        entityManager.flush();
        entityManager.clear();

        NodeWorkstream w1AfterW1 = nodeWorkstreamRepository.findById(fixture.workstreamId).orElseThrow();
        System.out.println("[NodeDeleteRestoreTest] after restore W1: w1=" + w1AfterW1.getIsActive());
        int activeAfterW1 = countActiveStates(fixture);
        System.out.println("[NodeDeleteRestoreTest] restored count after W1: "
                + (activeAfterW1 - activeBeforeW1));
        Assertions.assertTrue(Boolean.TRUE.equals(w1AfterW1.getIsActive()));
    }

    private WorkstreamFixture findWorkstreamWithTwoInitiativesAndActiveMeasures() {
        for (NodeWorkstream workstream : nodeWorkstreamRepository.findAll()) {
            if (!Boolean.TRUE.equals(workstream.getIsActive()) || !BUSINESS_ID.equals(workstream.getNodeBusinessId())) {
                continue;
            }
            // workstream 하위에 project가 없고, initiative가 2개 이상인 케이스만
            if (!nodeProjectRepository.findByNodeWorkstreamIdAndIsActiveTrue(workstream.getId()).isEmpty()) {
                continue;
            }
            List<NodeInitiative> initiatives =
                    nodeInitiativeRepository.findByNodeWorkstreamIdAndIsActiveTrue(workstream.getId());
            if (initiatives.size() < 2) {
                continue;
            }
            List<NodeInitiative> withMeasures = new ArrayList<>();
            for (NodeInitiative initiative : initiatives) {
                boolean hasActive = nodeMeasureRepository
                        .findByNodeBusinessIdAndYearAndIsActive(BUSINESS_ID, null, true, null)
                        .stream()
                        .anyMatch(m -> initiative.getId().equals(m.getNodeInitiativeId()));
                if (hasActive) {
                    withMeasures.add(initiative);
                }
            }
            if (withMeasures.size() < 2) {
                continue;
            }
            Long measureId1 = nodeMeasureRepository
                    .findByNodeBusinessIdAndYearAndIsActive(BUSINESS_ID, null, true, null)
                    .stream()
                    .filter(m -> withMeasures.get(0).getId().equals(m.getNodeInitiativeId()))
                    .findFirst().orElseThrow().getId();
            Long measureId2 = nodeMeasureRepository
                    .findByNodeBusinessIdAndYearAndIsActive(BUSINESS_ID, null, true, null)
                    .stream()
                    .filter(m -> withMeasures.get(1).getId().equals(m.getNodeInitiativeId()))
                    .findFirst().orElseThrow().getId();
            return new WorkstreamFixture(workstream.getId(),
                    withMeasures.get(0).getId(),
                    withMeasures.get(1).getId(),
                    measureId1,
                    measureId2);
        }
        return null;
    }

    private record WorkstreamFixture(Long workstreamId, Long initiativeId1, Long initiativeId2,
                                     Long measureId1, Long measureId2) {
    }

    private int countActiveStates(WorkstreamFixture fixture) {
        int count = 0;
        if (Boolean.TRUE.equals(nodeWorkstreamRepository.findById(fixture.workstreamId)
                .orElseThrow().getIsActive())) {
            count++;
        }
        if (Boolean.TRUE.equals(nodeInitiativeRepository.findById(fixture.initiativeId1)
                .orElseThrow().getIsActive())) {
            count++;
        }
        if (Boolean.TRUE.equals(nodeInitiativeRepository.findById(fixture.initiativeId2)
                .orElseThrow().getIsActive())) {
            count++;
        }
        if (Boolean.TRUE.equals(nodeMeasureRepository.findById(fixture.measureId1)
                .orElseThrow().getIsActive())) {
            count++;
        }
        if (Boolean.TRUE.equals(nodeMeasureRepository.findById(fixture.measureId2)
                .orElseThrow().getIsActive())) {
            count++;
        }
        return count;
    }

    private Optional<NodeInitiative> findInitiativeWithoutActiveMeasure(Long businessId) {
        List<NodeInitiative> initiatives = nodeInitiativeRepository.findByNodeBusinessIdAndIsActiveTrue(businessId);
        for (NodeInitiative initiative : initiatives) {
            boolean hasActiveMeasure = nodeMeasureRepository
                    .findByNodeBusinessIdAndYearAndIsActive(businessId, null, true, null)
                    .stream()
                    .anyMatch(m -> initiative.getId().equals(m.getNodeInitiativeId()));
            if (!hasActiveMeasure) {
                return Optional.of(initiative);
            }
        }
        return Optional.empty();
    }

    private Optional<Long> latestHistoryId() {
        return nodeDeleteHistoryRepository.findAll().stream()
                .map(NodeDeleteHistory::getId)
                .max(Comparator.naturalOrder());
    }

    private void setAuthentication(Long userId) {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(String.valueOf(userId),
                "N/A", List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
