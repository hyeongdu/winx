package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.application.dto.NodeDeleteHistoryItemDto;
import com.lge.winx.biz.biznodes.application.dto.NodeDeleteHistorySearchCommand;
import com.lge.winx.biz.biznodes.domain.NodeDeleteTableCode;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistory;
import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistoryDetail;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.port.NodePathQueryPort;
import com.lge.winx.biz.biznodes.persistence.repository.NodeDeleteHistoryDetailRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeDeleteHistoryRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeBusinessRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeFolderRepository;
import com.lge.winx.shared.paging.PageRes;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("local")
@Transactional
class NodeDeleteHistoryQueryServiceIntegrationTest {

    @Autowired
    private NodeDeleteHistoryQueryService nodeDeleteHistoryQueryService;

    @Autowired
    private NodeDeleteHistoryRepository nodeDeleteHistoryRepository;

    @Autowired
    private NodeDeleteHistoryDetailRepository nodeDeleteHistoryDetailRepository;

    @Autowired
    private NodePathQueryPort nodePathQueryPort;

    @Autowired
    private NodeBusinessRepository nodeBusinessRepository;

    @Autowired
    private NodeFolderRepository nodeFolderRepository;

    @Test
    @DisplayName("Local DB delete history search without keyword")
    void searchWithoutKeyword_localDb() {
        Optional<NodeDeleteHistory> history = findHistoryWithDetails();
        Assumptions.assumeTrue(history.isPresent(), "No delete history with details found.");

        NodeDeleteHistory target = history.get();
        NodeDeleteHistorySearchCommand command = new NodeDeleteHistorySearchCommand(
                target.getNodeBusinessId(),
                null,
                null,
                null,
                0,
                10
        );

        PageRes<List<NodeDeleteHistoryItemDto>> result = nodeDeleteHistoryQueryService.search(command);
        System.out.println("[NodeDeleteHistoryQueryTest] pageInfo=" + result.getPageInfo());
        Assertions.assertTrue(result.getPageInfo().getTotalElements() > 0);
        Assertions.assertTrue(result.getContent().stream()
                .anyMatch(item -> item.getHistoryId().equals(target.getId())));
    }

    @Test
    @DisplayName("Local DB delete history search with keyword")
    void searchWithKeyword_localDb() {
        Optional<NodeDeleteHistory> history = findHistoryWithDetails();
        Assumptions.assumeTrue(history.isPresent(), "No delete history with details found.");

        NodeDeleteHistory target = history.get();
        Optional<String> keywordOpt = findTopNodeNameKeyword(target.getId());
        Assumptions.assumeTrue(keywordOpt.isPresent(), "No resolvable node name for keyword search.");

        NodeDeleteHistorySearchCommand command = new NodeDeleteHistorySearchCommand(
                target.getNodeBusinessId(),
                keywordOpt.get(),
                null,
                null,
                0,
                10
        );

        PageRes<List<NodeDeleteHistoryItemDto>> result = nodeDeleteHistoryQueryService.search(command);
        System.out.println("[NodeDeleteHistoryQueryTest] pageInfo=" + result.getPageInfo());
        Assertions.assertTrue(result.getPageInfo().getTotalElements() > 0);
        Assertions.assertTrue(result.getContent().stream()
                .anyMatch(item -> item.getHistoryId().equals(target.getId())));
    }

    @Test
    @DisplayName("Local DB create history and list it")
    void createHistoryAndList_localDb() {
        NodeBusiness business = new NodeBusiness();
        business.setName("History Test Business");
        business.setIsActive(true);
        business.setIsHidden(false);
        business.setRegId("SYSTEM");
        business.setRegDtm(LocalDateTime.now());
        business = nodeBusinessRepository.save(business);

        NodeFolder folder = new NodeFolder();
        folder.setName("History Test Folder");
        folder.setNodeBusinessId(business.getId());
        folder.setLevel(1);
        folder.setIsActive(true);
        folder.setRegId("SYSTEM");
        folder.setRegDtm(LocalDateTime.now());
        folder = nodeFolderRepository.save(folder);

        NodeDeleteHistory history = NodeDeleteHistory.create(
                business.getId(), "SYSTEM", LocalDateTime.now());
        history = nodeDeleteHistoryRepository.save(history);
        Long historyId = history.getId();

        NodeDeleteHistoryDetail detail = NodeDeleteHistoryDetail.create(
                history.getId(),
                NodeDeleteTableCode.from(NodeType.FOLDER).code(),
                folder.getId(),
                "SYSTEM",
                LocalDateTime.now());
        nodeDeleteHistoryDetailRepository.save(detail);

        NodeDeleteHistorySearchCommand command = new NodeDeleteHistorySearchCommand(
                business.getId(),
                "History",
                null,
                null,
                0,
                10
        );
        PageRes<List<NodeDeleteHistoryItemDto>> result = nodeDeleteHistoryQueryService.search(command);
        System.out.println("[NodeDeleteHistoryQueryTest] pageInfo=" + result.getPageInfo());
        Assertions.assertTrue(result.getPageInfo().getTotalElements() > 0);
        NodeDeleteHistoryItemDto item = result.getContent().stream()
                .filter(it -> it.getHistoryId().equals(historyId))
                .findFirst()
                .orElseThrow();
        Assertions.assertEquals("folder", item.getNodeType());
        Assertions.assertEquals(folder.getName(), item.getNodeName());
        Assertions.assertTrue(item.getPath().contains(business.getName()));
    }

    private Optional<NodeDeleteHistory> findHistoryWithDetails() {
        return nodeDeleteHistoryRepository.findAll().stream()
                .filter(h -> !Boolean.TRUE.equals(h.getIsRollback()))
                .filter(h -> h.getNodeBusinessId() != null)
                .filter(h -> !nodeDeleteHistoryDetailRepository.findByNodeDeleteHistoryId(h.getId()).isEmpty())
                .findFirst();
    }

    private Optional<String> findTopNodeNameKeyword(Long historyId) {
        List<NodeDeleteHistoryDetail> details =
                nodeDeleteHistoryDetailRepository.findByNodeDeleteHistoryId(historyId);
        if (details.isEmpty()) {
            return Optional.empty();
        }

        NodeDeleteHistoryDetail topDetail = details.stream()
                .min(Comparator.comparing(NodeDeleteHistoryDetail::getNodeDeleteTableCode))
                .orElseThrow();

        NodeType type = NodeDeleteTableCode.fromCode(topDetail.getNodeDeleteTableCode()).type();
        Long nodeId = topDetail.getNodeRefId();

        String name = switch (type) {
            case FOLDER -> nodePathQueryPort.findFolderPath(nodeId)
                    .map(ctx -> ctx.getFolderName()).orElse(null);
            case MODULE -> nodePathQueryPort.findModulePath(nodeId)
                    .map(ctx -> ctx.getModuleName()).orElse(null);
            case WORKSTREAM -> nodePathQueryPort.findWorkstreamPath(nodeId)
                    .map(ctx -> ctx.getWorkstreamName()).orElse(null);
            case PROJECT -> nodePathQueryPort.findProjectPath(nodeId)
                    .map(ctx -> ctx.getProjectName()).orElse(null);
            case INITIATIVE -> nodePathQueryPort.findInitiativePath(nodeId)
                    .map(ctx -> ctx.getInitiativeName()).orElse(null);
            case MEASURE -> nodePathQueryPort.findMeasurePath(nodeId)
                    .map(ctx -> ctx.getMeasureName()).orElse(null);
            default -> null;
        };

        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        String keyword = name.length() > 2 ? name.substring(0, 2) : name;
        return Optional.of(keyword);
    }
}
