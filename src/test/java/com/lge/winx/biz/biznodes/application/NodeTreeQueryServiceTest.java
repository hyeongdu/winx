package com.lge.winx.biz.biznodes.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lge.winx.biz.biznodes.api.dto.NodeTreeNodeDto;
import com.lge.winx.biz.biznodes.api.dto.NodeTreeResponse;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeTreeQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.shared.exception.CustomApiException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NodeTreeQueryServiceTest {

    @Mock
    private NodeTreeQueryPort nodeTreeQueryPort;

    @InjectMocks
    private NodeTreeQueryService nodeTreeQueryService;

    private static final Long BUSINESS_ID = 1L;
    private static final Integer YEAR = 2024;
    private static final String REG_ID = "tester";
    private static final LocalDateTime NOW = LocalDateTime.now();

    // ── fixtures ──────────────────────────────────────────────────────────────

    private NodeBusiness business(Long id, String name) {
        NodeBusiness b = new NodeBusiness();
        b.setId(id);
        b.setName(name);
        return b;
    }

    private NodeFolder folder(Long id, String name, Long businessId) {
        NodeFolder f = new NodeFolder();
        f.setId(id);
        f.setName(name);
        f.setNodeBusinessId(businessId);
        return f;
    }

    // id 세팅 헬퍼 (엔티티 id는 @GeneratedValue라 리플렉션으로 주입)
    private <T> T withId(T entity, Long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }

    private NodeModule module(Long id, String name, Long businessId, Long folderId) {
        NodeModule m = NodeModule.create(name, businessId, folderId,
                null, null, null, null, REG_ID, NOW);
        return withId(m, id);
    }

    private NodeWorkstream workstream(Long id, String name, Long businessId, Long moduleId) {
        NodeWorkstream w = NodeWorkstream.create(name, businessId, moduleId,
                null, null, null, null, REG_ID, NOW);
        return withId(w, id);
    }

    private NodeProject project(Long id, String name, Long businessId, Long workstreamId) {
        NodeProject p = NodeProject.create(name, businessId, workstreamId,
                null, null, null, null, REG_ID, NOW);
        return withId(p, id);
    }

    private NodeInitiative initiative(Long id, String name, Long businessId,
            Long workstreamId, Long projectId) {
        NodeInitiative i = NodeInitiative.create(name, businessId, workstreamId, projectId,
                null, null, null, null, REG_ID, NOW);
        return withId(i, id);
    }

    private NodeMeasure measure(Long id, String name, Long businessId,
            Long initiativeId, String levelCode, String trackingId) {
        NodeMeasure m = new NodeMeasure();
        m.setId(id);
        m.setName(name);
        m.setNodeBusinessId(businessId);
        m.setNodeInitiativeId(initiativeId);
        m.setMeasureLevelCode(levelCode);
        m.setTrackingId(trackingId);
        m.setIsActive(true);
        m.setRegId(REG_ID);
        m.setRegDtm(NOW);
        return m;
    }

    // ── 공통 포트 mock 세팅 ────────────────────────────────────────────────────

    private void mockEmptyTree(NodeBusiness biz) {
        given(nodeTreeQueryPort.findBusinessById(BUSINESS_ID)).willReturn(Optional.of(biz));
        given(nodeTreeQueryPort.findFoldersByBusinessId(BUSINESS_ID)).willReturn(List.of());
        given(nodeTreeQueryPort.findModulesByBusinessId(BUSINESS_ID)).willReturn(List.of());
        given(nodeTreeQueryPort.findWorkstreamsByModuleIds(anyList())).willReturn(List.of());
        given(nodeTreeQueryPort.findProjectsByWorkstreamIds(anyList())).willReturn(List.of());
        given(nodeTreeQueryPort.findInitiativesByBusinessId(BUSINESS_ID)).willReturn(List.of());
        given(nodeTreeQueryPort.findMeasuresByBusinessIdAndYear(BUSINESS_ID, YEAR)).willReturn(List.of());
    }

    // ══════════════════════════════════════════════════════════════════════════
    // 1. 기본 트리 구조 검증
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("business가 존재하지 않으면 CustomApiException을 던진다")
    void getTree_businessNotFound_throwsException() {
        given(nodeTreeQueryPort.findBusinessById(BUSINESS_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> nodeTreeQueryService.getTree(BUSINESS_ID, YEAR))
                .isInstanceOf(CustomApiException.class);
    }

    @Test
    @DisplayName("노드가 없는 business는 루트만 반환한다")
    void getTree_emptyBusiness_returnsRootOnly() {
        NodeBusiness biz = business(BUSINESS_ID, "DX Transformation");
        mockEmptyTree(biz);

        NodeTreeResponse result = nodeTreeQueryService.getTree(BUSINESS_ID, YEAR);

        NodeTreeNodeDto root = result.getRoot();
        assertThat(root.getId()).isEqualTo(BUSINESS_ID);
        assertThat(root.getNodeType()).isEqualTo(NodeType.BUSINESS.value());
        assertThat(root.getName()).isEqualTo("DX Transformation");
        assertThat(root.getChildren()).isEmpty();
        assertThat(root.getMeasureCount()).isEqualTo(0);
    }

    @Test
    @DisplayName("전체 트리 구조(business→folder→module→workstream→project→initiative→measure)가 올바르게 조립된다")
    void getTree_fullStructure_assemblesTreeCorrectly() {
        // Given
        NodeBusiness biz = business(BUSINESS_ID, "BIZ");
        NodeFolder folder = folder(10L, "Folder A", BUSINESS_ID);
        NodeModule module = module(20L, "Module A", BUSINESS_ID, 10L);
        NodeWorkstream ws = workstream(30L, "WS A", BUSINESS_ID, 20L);
        NodeProject proj = project(40L, "Proj A", BUSINESS_ID, 30L);
        NodeInitiative init = initiative(50L, "Init A", BUSINESS_ID, null, 40L);
        NodeMeasure m1 = measure(60L, "Measure A", BUSINESS_ID, 50L, "IL1", "M-0001");
        NodeMeasure m2 = measure(61L, "Measure B", BUSINESS_ID, 50L, "IL2", "M-0002");

        given(nodeTreeQueryPort.findBusinessById(BUSINESS_ID)).willReturn(Optional.of(biz));
        given(nodeTreeQueryPort.findFoldersByBusinessId(BUSINESS_ID)).willReturn(List.of(folder));
        given(nodeTreeQueryPort.findModulesByBusinessId(BUSINESS_ID)).willReturn(List.of(module));
        given(nodeTreeQueryPort.findWorkstreamsByModuleIds(List.of(20L))).willReturn(List.of(ws));
        given(nodeTreeQueryPort.findProjectsByWorkstreamIds(List.of(30L))).willReturn(List.of(proj));
        given(nodeTreeQueryPort.findInitiativesByBusinessId(BUSINESS_ID)).willReturn(List.of(init));
        given(nodeTreeQueryPort.findMeasuresByBusinessIdAndYear(BUSINESS_ID, YEAR)).willReturn(List.of(m1, m2));

        // When
        NodeTreeResponse result = nodeTreeQueryService.getTree(BUSINESS_ID, YEAR);

        // Then - 트리 구조 검증
        NodeTreeNodeDto root = result.getRoot();
        NodeTreeNodeDto folderNode = root.getChildren().get(0);
        NodeTreeNodeDto moduleNode = folderNode.getChildren().get(0);
        NodeTreeNodeDto wsNode = moduleNode.getChildren().get(0);
        NodeTreeNodeDto projNode = wsNode.getChildren().get(0);
        NodeTreeNodeDto initNode = projNode.getChildren().get(0);

        assertThat(folderNode.getNodeType()).isEqualTo(NodeType.FOLDER.value());
        assertThat(moduleNode.getNodeType()).isEqualTo(NodeType.MODULE.value());
        assertThat(wsNode.getNodeType()).isEqualTo(NodeType.WORKSTREAM.value());
        assertThat(projNode.getNodeType()).isEqualTo(NodeType.PROJECT.value());
        assertThat(initNode.getNodeType()).isEqualTo(NodeType.INITIATIVE.value());
        assertThat(initNode.getChildren()).hasSize(2);
        assertThat(initNode.getChildren())
                .extracting(NodeTreeNodeDto::getNodeType)
                .containsOnly(NodeType.MEASURE.value());
    }

    // ══════════════════════════════════════════════════════════════════════════
    // 2. measureCount 합산 검증
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("measure 노드의 measureCount는 1이다")
    void getTree_measureNode_hasMeasureCountOne() {
        NodeBusiness biz = business(BUSINESS_ID, "BIZ");
        NodeModule module = module(20L, "Module A", BUSINESS_ID, null);
        NodeWorkstream ws = workstream(30L, "WS A", BUSINESS_ID, 20L);
        NodeInitiative init = initiative(50L, "Init A", BUSINESS_ID, 30L, null);
        NodeMeasure m = measure(60L, "Measure A", BUSINESS_ID, 50L, "IL1", "M-0001");

        given(nodeTreeQueryPort.findBusinessById(BUSINESS_ID)).willReturn(Optional.of(biz));
        given(nodeTreeQueryPort.findFoldersByBusinessId(BUSINESS_ID)).willReturn(List.of());
        given(nodeTreeQueryPort.findModulesByBusinessId(BUSINESS_ID)).willReturn(List.of(module));
        given(nodeTreeQueryPort.findWorkstreamsByModuleIds(List.of(20L))).willReturn(List.of(ws));
        given(nodeTreeQueryPort.findProjectsByWorkstreamIds(List.of(30L))).willReturn(List.of());
        given(nodeTreeQueryPort.findInitiativesByBusinessId(BUSINESS_ID)).willReturn(List.of(init));
        given(nodeTreeQueryPort.findMeasuresByBusinessIdAndYear(BUSINESS_ID, YEAR)).willReturn(List.of(m));

        NodeTreeResponse result = nodeTreeQueryService.getTree(BUSINESS_ID, YEAR);

        NodeTreeNodeDto measureNode = result.getRoot()   // business
                .getChildren().get(0)                    // module
                .getChildren().get(0)                    // workstream
                .getChildren().get(0)                    // initiative
                .getChildren().get(0);                   // measure

        assertThat(measureNode.getMeasureCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("Measure 노드에 isSecure가 반영된다")
    void getTree_measureNode_includesIsSecure() {
        NodeBusiness biz = business(BUSINESS_ID, "BIZ");
        NodeModule module = module(20L, "Module A", BUSINESS_ID, null);
        NodeWorkstream ws = workstream(30L, "WS A", BUSINESS_ID, 20L);
        NodeInitiative init = initiative(50L, "Init A", BUSINESS_ID, 30L, null);
        NodeMeasure secured = measure(60L, "Secured M", BUSINESS_ID, 50L, "IL1", "M-0001");
        secured.setIsSecure(true);
        NodeMeasure open = measure(61L, "Open M", BUSINESS_ID, 50L, "IL1", "M-0002");
        open.setIsSecure(false);

        given(nodeTreeQueryPort.findBusinessById(BUSINESS_ID)).willReturn(Optional.of(biz));
        given(nodeTreeQueryPort.findFoldersByBusinessId(BUSINESS_ID)).willReturn(List.of());
        given(nodeTreeQueryPort.findModulesByBusinessId(BUSINESS_ID)).willReturn(List.of(module));
        given(nodeTreeQueryPort.findWorkstreamsByModuleIds(List.of(20L))).willReturn(List.of(ws));
        given(nodeTreeQueryPort.findProjectsByWorkstreamIds(List.of(30L))).willReturn(List.of());
        given(nodeTreeQueryPort.findInitiativesByBusinessId(BUSINESS_ID)).willReturn(List.of(init));
        given(nodeTreeQueryPort.findMeasuresByBusinessIdAndYear(BUSINESS_ID, YEAR)).willReturn(List.of(secured, open));

        NodeTreeResponse result = nodeTreeQueryService.getTree(BUSINESS_ID, YEAR);

        List<NodeTreeNodeDto> measureNodes = result.getRoot()
                .getChildren().get(0)
                .getChildren().get(0)
                .getChildren().get(0)
                .getChildren();
        assertThat(measureNodes).hasSize(2);
        assertThat(measureNodes)
                .filteredOn(n -> "Secured M".equals(n.getName()))
                .singleElement()
                .satisfies(n -> assertThat(n.getIsSecure()).isTrue());
        assertThat(measureNodes)
                .filteredOn(n -> "Open M".equals(n.getName()))
                .singleElement()
                .satisfies(n -> assertThat(n.getIsSecure()).isFalse());
    }

    @Test
    @DisplayName("initiative의 measureCount는 하위 measure 개수의 합이다")
    void getTree_initiative_measureCountSumsChildren() {
        NodeBusiness biz = business(BUSINESS_ID, "BIZ");
        NodeModule module = module(20L, "Module A", BUSINESS_ID, null);
        NodeWorkstream ws = workstream(30L, "WS A", BUSINESS_ID, 20L);
        NodeInitiative init = initiative(50L, "Init A", BUSINESS_ID, 30L, null);
        NodeMeasure m1 = measure(60L, "Measure A", BUSINESS_ID, 50L, "IL1", "M-0001");
        NodeMeasure m2 = measure(61L, "Measure B", BUSINESS_ID, 50L, "IL2", "M-0002");
        NodeMeasure m3 = measure(62L, "Measure C", BUSINESS_ID, 50L, "IL1", "M-0003");

        given(nodeTreeQueryPort.findBusinessById(BUSINESS_ID)).willReturn(Optional.of(biz));
        given(nodeTreeQueryPort.findFoldersByBusinessId(BUSINESS_ID)).willReturn(List.of());
        given(nodeTreeQueryPort.findModulesByBusinessId(BUSINESS_ID)).willReturn(List.of(module));
        given(nodeTreeQueryPort.findWorkstreamsByModuleIds(List.of(20L))).willReturn(List.of(ws));
        given(nodeTreeQueryPort.findProjectsByWorkstreamIds(List.of(30L))).willReturn(List.of());
        given(nodeTreeQueryPort.findInitiativesByBusinessId(BUSINESS_ID)).willReturn(List.of(init));
        given(nodeTreeQueryPort.findMeasuresByBusinessIdAndYear(BUSINESS_ID, YEAR))
                .willReturn(List.of(m1, m2, m3));

        NodeTreeResponse result = nodeTreeQueryService.getTree(BUSINESS_ID, YEAR);

        NodeTreeNodeDto initNode = result.getRoot()
                .getChildren().get(0)  // module
                .getChildren().get(0)  // workstream
                .getChildren().get(0); // initiative

        assertThat(initNode.getMeasureCount()).isEqualTo(3);
    }

    @Test
    @DisplayName("business의 measureCount는 전체 subtree measure 개수의 합이다")
    void getTree_business_measureCountSumsEntireSubtree() {
        // Given - module 2개, 각각 workstream → initiative → measure 구조
        NodeBusiness biz = business(BUSINESS_ID, "BIZ");
        NodeModule moduleA = module(20L, "Module A", BUSINESS_ID, null);
        NodeModule moduleB = module(21L, "Module B", BUSINESS_ID, null);
        NodeWorkstream wsA = workstream(30L, "WS A", BUSINESS_ID, 20L);
        NodeWorkstream wsB = workstream(31L, "WS B", BUSINESS_ID, 21L);
        NodeInitiative initA = initiative(50L, "Init A", BUSINESS_ID, 30L, null);
        NodeInitiative initB = initiative(51L, "Init B", BUSINESS_ID, 31L, null);
        NodeMeasure m1 = measure(60L, "Measure A", BUSINESS_ID, 50L, "IL1", "M-0001");
        NodeMeasure m2 = measure(61L, "Measure B", BUSINESS_ID, 51L, "IL1", "M-0002");
        NodeMeasure m3 = measure(62L, "Measure C", BUSINESS_ID, 51L, "IL2", "M-0003");

        given(nodeTreeQueryPort.findBusinessById(BUSINESS_ID)).willReturn(Optional.of(biz));
        given(nodeTreeQueryPort.findFoldersByBusinessId(BUSINESS_ID)).willReturn(List.of());
        given(nodeTreeQueryPort.findModulesByBusinessId(BUSINESS_ID)).willReturn(List.of(moduleA, moduleB));
        given(nodeTreeQueryPort.findWorkstreamsByModuleIds(List.of(20L, 21L))).willReturn(List.of(wsA, wsB));
        given(nodeTreeQueryPort.findProjectsByWorkstreamIds(List.of(30L, 31L))).willReturn(List.of());
        given(nodeTreeQueryPort.findInitiativesByBusinessId(BUSINESS_ID)).willReturn(List.of(initA, initB));
        given(nodeTreeQueryPort.findMeasuresByBusinessIdAndYear(BUSINESS_ID, YEAR))
                .willReturn(List.of(m1, m2, m3));

        // When
        NodeTreeResponse result = nodeTreeQueryService.getTree(BUSINESS_ID, YEAR);

        // Then
        assertThat(result.getRoot().getMeasureCount()).isEqualTo(3);
        assertThat(result.getRoot().getChildren().get(0).getMeasureCount()).isEqualTo(1); // moduleA
        assertThat(result.getRoot().getChildren().get(1).getMeasureCount()).isEqualTo(2); // moduleB
    }

    @Test
    @DisplayName("business(root)의 measureCount에서 is_tmp 모듈 서브트리 measure는 제외한다")
    void getTree_business_measureCountExcludesTmpModuleSubtrees() {
        NodeBusiness biz = business(BUSINESS_ID, "BIZ");
        NodeModule normalModule = module(20L, "Normal", BUSINESS_ID, null);
        NodeModule tmpModule = withId(NodeModule.createTemp("Tmp", BUSINESS_ID, REG_ID, NOW), 21L);
        NodeWorkstream wsNormal = workstream(30L, "WS N", BUSINESS_ID, 20L);
        NodeWorkstream wsTmp = workstream(31L, "WS T", BUSINESS_ID, 21L);
        NodeInitiative initNormal = initiative(50L, "Init N", BUSINESS_ID, 30L, null);
        NodeInitiative initTmp = initiative(51L, "Init T", BUSINESS_ID, 31L, null);
        NodeMeasure mNormal = measure(60L, "M1", BUSINESS_ID, 50L, "IL1", "M-0001");
        NodeMeasure mTmp1 = measure(61L, "M2", BUSINESS_ID, 51L, "IL1", "M-0002");
        NodeMeasure mTmp2 = measure(62L, "M3", BUSINESS_ID, 51L, "IL2", "M-0003");

        given(nodeTreeQueryPort.findBusinessById(BUSINESS_ID)).willReturn(Optional.of(biz));
        given(nodeTreeQueryPort.findFoldersByBusinessId(BUSINESS_ID)).willReturn(List.of());
        given(nodeTreeQueryPort.findModulesByBusinessId(BUSINESS_ID))
                .willReturn(List.of(normalModule, tmpModule));
        given(nodeTreeQueryPort.findWorkstreamsByModuleIds(List.of(20L, 21L)))
                .willReturn(List.of(wsNormal, wsTmp));
        given(nodeTreeQueryPort.findProjectsByWorkstreamIds(List.of(30L, 31L))).willReturn(List.of());
        given(nodeTreeQueryPort.findInitiativesByBusinessId(BUSINESS_ID))
                .willReturn(List.of(initNormal, initTmp));
        given(nodeTreeQueryPort.findMeasuresByBusinessIdAndYear(BUSINESS_ID, YEAR))
                .willReturn(List.of(mNormal, mTmp1, mTmp2));

        NodeTreeResponse result = nodeTreeQueryService.getTree(BUSINESS_ID, YEAR);

        assertThat(result.getRoot().getMeasureCount()).isEqualTo(1);
        assertThat(result.getRoot().getChildren().stream()
                .filter(n -> "Tmp".equals(n.getName()))
                .findFirst()
                .orElseThrow()
                .getMeasureCount()).isEqualTo(2);
        assertThat(result.getRoot().getChildren().stream()
                .filter(n -> "Normal".equals(n.getName()))
                .findFirst()
                .orElseThrow()
                .getMeasureCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("measure가 없는 initiative의 measureCount는 0이다")
    void getTree_initiativeWithNoMeasures_hasMeasureCountZero() {
        NodeBusiness biz = business(BUSINESS_ID, "BIZ");
        NodeModule module = module(20L, "Module A", BUSINESS_ID, null);
        NodeWorkstream ws = workstream(30L, "WS A", BUSINESS_ID, 20L);
        NodeInitiative init = initiative(50L, "Init A", BUSINESS_ID, 30L, null);

        given(nodeTreeQueryPort.findBusinessById(BUSINESS_ID)).willReturn(Optional.of(biz));
        given(nodeTreeQueryPort.findFoldersByBusinessId(BUSINESS_ID)).willReturn(List.of());
        given(nodeTreeQueryPort.findModulesByBusinessId(BUSINESS_ID)).willReturn(List.of(module));
        given(nodeTreeQueryPort.findWorkstreamsByModuleIds(List.of(20L))).willReturn(List.of(ws));
        given(nodeTreeQueryPort.findProjectsByWorkstreamIds(List.of(30L))).willReturn(List.of());
        given(nodeTreeQueryPort.findInitiativesByBusinessId(BUSINESS_ID)).willReturn(List.of(init));
        given(nodeTreeQueryPort.findMeasuresByBusinessIdAndYear(BUSINESS_ID, YEAR)).willReturn(List.of());

        NodeTreeResponse result = nodeTreeQueryService.getTree(BUSINESS_ID, YEAR);

        NodeTreeNodeDto initNode = result.getRoot()
                .getChildren().get(0)
                .getChildren().get(0)
                .getChildren().get(0);

        assertThat(initNode.getMeasureCount()).isEqualTo(0);
    }

    // ══════════════════════════════════════════════════════════════════════════
    // 3. 부모 없는 노드 예외 검증
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("module의 folderId가 존재하지 않는 folder를 참조하면 CustomApiException을 던진다")
    void getTree_moduleWithInvalidFolderId_throwsException() {
        NodeBusiness biz = business(BUSINESS_ID, "BIZ");
        NodeModule module = module(20L, "Module A", BUSINESS_ID, 999L); // 없는 folder

        given(nodeTreeQueryPort.findBusinessById(BUSINESS_ID)).willReturn(Optional.of(biz));
        given(nodeTreeQueryPort.findFoldersByBusinessId(BUSINESS_ID)).willReturn(List.of());
        given(nodeTreeQueryPort.findModulesByBusinessId(BUSINESS_ID)).willReturn(List.of(module));

        assertThatThrownBy(() -> nodeTreeQueryService.getTree(BUSINESS_ID, YEAR))
                .isInstanceOf(CustomApiException.class);
    }

    @Test
    @DisplayName("initiative의 부모 project가 존재하지 않으면 CustomApiException을 던진다")
    void getTree_initiativeWithInvalidProjectId_throwsException() {
        NodeBusiness biz = business(BUSINESS_ID, "BIZ");
        NodeModule module = module(20L, "Module A", BUSINESS_ID, null);
        NodeWorkstream ws = workstream(30L, "WS A", BUSINESS_ID, 20L);
        NodeInitiative init = initiative(50L, "Init A", BUSINESS_ID, null, 999L); // 없는 project

        given(nodeTreeQueryPort.findBusinessById(BUSINESS_ID)).willReturn(Optional.of(biz));
        given(nodeTreeQueryPort.findFoldersByBusinessId(BUSINESS_ID)).willReturn(List.of());
        given(nodeTreeQueryPort.findModulesByBusinessId(BUSINESS_ID)).willReturn(List.of(module));
        given(nodeTreeQueryPort.findWorkstreamsByModuleIds(List.of(20L))).willReturn(List.of(ws));
        given(nodeTreeQueryPort.findProjectsByWorkstreamIds(List.of(30L))).willReturn(List.of());
        given(nodeTreeQueryPort.findInitiativesByBusinessId(BUSINESS_ID)).willReturn(List.of(init));

        assertThatThrownBy(() -> nodeTreeQueryService.getTree(BUSINESS_ID, YEAR))
                .isInstanceOf(CustomApiException.class);
    }

    // ══════════════════════════════════════════════════════════════════════════
    // 4. 정렬 검증
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("folder 하위 노드들은 이름 오름차순으로 정렬된다")
    void getTree_folders_sortedByNameAscending() {
        NodeBusiness biz = business(BUSINESS_ID, "BIZ");
        NodeFolder folderC = folder(10L, "C-Folder", BUSINESS_ID);
        NodeFolder folderA = folder(11L, "A-Folder", BUSINESS_ID);
        NodeFolder folderB = folder(12L, "B-Folder", BUSINESS_ID);

        given(nodeTreeQueryPort.findBusinessById(BUSINESS_ID)).willReturn(Optional.of(biz));
        given(nodeTreeQueryPort.findFoldersByBusinessId(BUSINESS_ID))
                .willReturn(List.of(folderC, folderA, folderB));
        given(nodeTreeQueryPort.findModulesByBusinessId(BUSINESS_ID)).willReturn(List.of());
        given(nodeTreeQueryPort.findWorkstreamsByModuleIds(anyList())).willReturn(List.of());
        given(nodeTreeQueryPort.findProjectsByWorkstreamIds(anyList())).willReturn(List.of());
        given(nodeTreeQueryPort.findInitiativesByBusinessId(BUSINESS_ID)).willReturn(List.of());
        given(nodeTreeQueryPort.findMeasuresByBusinessIdAndYear(BUSINESS_ID, YEAR)).willReturn(List.of());

        NodeTreeResponse result = nodeTreeQueryService.getTree(BUSINESS_ID, YEAR);

        assertThat(result.getRoot().getChildren())
                .extracting(NodeTreeNodeDto::getName)
                .containsExactly("A-Folder", "B-Folder", "C-Folder");
    }

    @Test
    @DisplayName("isTmp=true인 module은 일반 module 뒤에 정렬된다")
    void getTree_modules_tmpModuleSortedLast() {
        NodeBusiness biz = business(BUSINESS_ID, "BIZ");
        NodeModule tmpModule = withId(NodeModule.createTemp("Z-Tmp", BUSINESS_ID, REG_ID, NOW), 21L);
        NodeModule normalModule = module(20L, "A-Normal", BUSINESS_ID, null);

        given(nodeTreeQueryPort.findBusinessById(BUSINESS_ID)).willReturn(Optional.of(biz));
        given(nodeTreeQueryPort.findFoldersByBusinessId(BUSINESS_ID)).willReturn(List.of());
        given(nodeTreeQueryPort.findModulesByBusinessId(BUSINESS_ID))
                .willReturn(List.of(tmpModule, normalModule)); // tmp가 먼저 들어와도
        given(nodeTreeQueryPort.findWorkstreamsByModuleIds(anyList())).willReturn(List.of());
        given(nodeTreeQueryPort.findProjectsByWorkstreamIds(anyList())).willReturn(List.of());
        given(nodeTreeQueryPort.findInitiativesByBusinessId(BUSINESS_ID)).willReturn(List.of());
        given(nodeTreeQueryPort.findMeasuresByBusinessIdAndYear(BUSINESS_ID, YEAR)).willReturn(List.of());

        NodeTreeResponse result = nodeTreeQueryService.getTree(BUSINESS_ID, YEAR);

        assertThat(result.getRoot().getChildren())
                .extracting(NodeTreeNodeDto::getName)
                .containsExactly("A-Normal", "Z-Tmp");
    }

    // ══════════════════════════════════════════════════════════════════════════
    // 5. initiative 부모 분기 검증
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("initiative가 project 하위일 때 project 노드의 children에 포함된다")
    void getTree_initiativeUnderProject_attachedToProject() {
        NodeBusiness biz = business(BUSINESS_ID, "BIZ");
        NodeModule module = module(20L, "Module A", BUSINESS_ID, null);
        NodeWorkstream ws = workstream(30L, "WS A", BUSINESS_ID, 20L);
        NodeProject proj = project(40L, "Proj A", BUSINESS_ID, 30L);
        NodeInitiative init = initiative(50L, "Init A", BUSINESS_ID, null, 40L); // project 하위

        given(nodeTreeQueryPort.findBusinessById(BUSINESS_ID)).willReturn(Optional.of(biz));
        given(nodeTreeQueryPort.findFoldersByBusinessId(BUSINESS_ID)).willReturn(List.of());
        given(nodeTreeQueryPort.findModulesByBusinessId(BUSINESS_ID)).willReturn(List.of(module));
        given(nodeTreeQueryPort.findWorkstreamsByModuleIds(List.of(20L))).willReturn(List.of(ws));
        given(nodeTreeQueryPort.findProjectsByWorkstreamIds(List.of(30L))).willReturn(List.of(proj));
        given(nodeTreeQueryPort.findInitiativesByBusinessId(BUSINESS_ID)).willReturn(List.of(init));
        given(nodeTreeQueryPort.findMeasuresByBusinessIdAndYear(BUSINESS_ID, YEAR)).willReturn(List.of());

        NodeTreeResponse result = nodeTreeQueryService.getTree(BUSINESS_ID, YEAR);

        NodeTreeNodeDto projNode = result.getRoot()
                .getChildren().get(0)  // module
                .getChildren().get(0)  // workstream
                .getChildren().get(0); // project

        assertThat(projNode.getNodeType()).isEqualTo(NodeType.PROJECT.value());
        assertThat(projNode.getChildren()).hasSize(1);
        assertThat(projNode.getChildren().get(0).getNodeType()).isEqualTo(NodeType.INITIATIVE.value());
    }

    @Test
    @DisplayName("initiative가 workstream 하위일 때 workstream 노드의 children에 포함된다")
    void getTree_initiativeUnderWorkstream_attachedToWorkstream() {
        NodeBusiness biz = business(BUSINESS_ID, "BIZ");
        NodeModule module = module(20L, "Module A", BUSINESS_ID, null);
        NodeWorkstream ws = workstream(30L, "WS A", BUSINESS_ID, 20L);
        NodeInitiative init = initiative(50L, "Init A", BUSINESS_ID, 30L, null); // workstream 하위

        given(nodeTreeQueryPort.findBusinessById(BUSINESS_ID)).willReturn(Optional.of(biz));
        given(nodeTreeQueryPort.findFoldersByBusinessId(BUSINESS_ID)).willReturn(List.of());
        given(nodeTreeQueryPort.findModulesByBusinessId(BUSINESS_ID)).willReturn(List.of(module));
        given(nodeTreeQueryPort.findWorkstreamsByModuleIds(List.of(20L))).willReturn(List.of(ws));
        given(nodeTreeQueryPort.findProjectsByWorkstreamIds(List.of(30L))).willReturn(List.of());
        given(nodeTreeQueryPort.findInitiativesByBusinessId(BUSINESS_ID)).willReturn(List.of(init));
        given(nodeTreeQueryPort.findMeasuresByBusinessIdAndYear(BUSINESS_ID, YEAR)).willReturn(List.of());

        NodeTreeResponse result = nodeTreeQueryService.getTree(BUSINESS_ID, YEAR);

        NodeTreeNodeDto wsNode = result.getRoot()
                .getChildren().get(0)  // module
                .getChildren().get(0); // workstream

        assertThat(wsNode.getChildren()).hasSize(1);
        assertThat(wsNode.getChildren().get(0).getNodeType()).isEqualTo(NodeType.INITIATIVE.value());
    }

    // ══════════════════════════════════════════════════════════════════════════
    // 6. measure 필드 검증
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("measure 노드는 measureLevel과 trackingId를 포함한다")
    void getTree_measureNode_hasMeasureLevelAndTrackingId() {
        NodeBusiness biz = business(BUSINESS_ID, "BIZ");
        NodeModule module = module(20L, "Module A", BUSINESS_ID, null);
        NodeWorkstream ws = workstream(30L, "WS A", BUSINESS_ID, 20L);
        NodeInitiative init = initiative(50L, "Init A", BUSINESS_ID, 30L, null);
        NodeMeasure m = measure(60L, "Measure A", BUSINESS_ID, 50L, "IL2", "M-0001");

        given(nodeTreeQueryPort.findBusinessById(BUSINESS_ID)).willReturn(Optional.of(biz));
        given(nodeTreeQueryPort.findFoldersByBusinessId(BUSINESS_ID)).willReturn(List.of());
        given(nodeTreeQueryPort.findModulesByBusinessId(BUSINESS_ID)).willReturn(List.of(module));
        given(nodeTreeQueryPort.findWorkstreamsByModuleIds(List.of(20L))).willReturn(List.of(ws));
        given(nodeTreeQueryPort.findProjectsByWorkstreamIds(List.of(30L))).willReturn(List.of());
        given(nodeTreeQueryPort.findInitiativesByBusinessId(BUSINESS_ID)).willReturn(List.of(init));
        given(nodeTreeQueryPort.findMeasuresByBusinessIdAndYear(BUSINESS_ID, YEAR)).willReturn(List.of(m));

        NodeTreeResponse result = nodeTreeQueryService.getTree(BUSINESS_ID, YEAR);

        NodeTreeNodeDto measureNode = result.getRoot()
                .getChildren().get(0)
                .getChildren().get(0)
                .getChildren().get(0)
                .getChildren().get(0);

        assertThat(measureNode.getTrackingId()).isEqualTo("M-0001");
        assertThat(measureNode.getMeasureLevel()).isEqualTo(2); // "IL2" → 2
        assertThat(measureNode.getMeasureCount()).isEqualTo(1);
    }
}
