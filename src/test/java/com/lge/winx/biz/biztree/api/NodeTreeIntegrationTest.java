package com.lge.winx.biz.biztree.api;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lge.winx.biz.biznodes.api.dto.NodeTreeNodeDto;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.repository.NodeBusinessRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeFolderRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeInitiativeRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeModuleRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeProjectRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeWorkstreamRepository;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.Map;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class NodeTreeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NodeBusinessRepository nodeBusinessRepository;

    @Autowired
    private NodeFolderRepository nodeFolderRepository;

    @Autowired
    private NodeModuleRepository nodeModuleRepository;

    @Autowired
    private NodeWorkstreamRepository nodeWorkstreamRepository;

    @Autowired
    private NodeProjectRepository nodeProjectRepository;

    @Autowired
    private NodeInitiativeRepository nodeInitiativeRepository;

    @Autowired
    private NodeMeasureRepository nodeMeasureRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("GET /v1/nodes/tree returns full tree with measures")
    void getNodeTree_integration() throws Exception {
        NodeBusiness business = new NodeBusiness();
        business.setName("Biz A");
        business.setIsActive(true);
        business.setRegId("test");
        business = nodeBusinessRepository.save(business);
        entityManager.flush();
        entityManager.refresh(business);
        System.out.println("NodeBusiness regDtm=" + business.getRegDtm());

        NodeFolder rootFolder = new NodeFolder();
        rootFolder.setName("Folder A");
        rootFolder.setNodeBusinessId(business.getId());
        rootFolder.setIsActive(true);
        rootFolder.setRegId("test");
        rootFolder.setLevel(1);
        rootFolder = nodeFolderRepository.save(rootFolder);

        NodeFolder childFolder = new NodeFolder();
        childFolder.setName("Folder B");
        childFolder.setIsActive(true);
        childFolder.setRegId("test");
        childFolder.setLevel(2);
        childFolder = nodeFolderRepository.save(childFolder);

        NodeModule module = new NodeModule();
        module.setName("Module A");
        module.setNodeFolderId(rootFolder.getId());
        module.setIsActive(true);
        module.setRegId("test");
        module = nodeModuleRepository.save(module);

        NodeWorkstream workstream = new NodeWorkstream();
        workstream.setName("Workstream A");
        workstream.setNodeModuleId(module.getId());
        workstream.setIsActive(true);
        workstream.setRegId("test");
        workstream = nodeWorkstreamRepository.save(workstream);

        NodeProject project = new NodeProject();
        project.setName("Project A");
        project.setNodeWorkstreamId(workstream.getId());
        project.setIsActive(true);
        project.setRegId("test");
        project = nodeProjectRepository.save(project);

        NodeInitiative initiative = new NodeInitiative();
        initiative.setName("Initiative A");
        initiative.setNodeWorkstreamId(workstream.getId());
        initiative.setIsActive(true);
        initiative.setRegId("test");
        initiative = nodeInitiativeRepository.save(initiative);

        NodeMeasure measure = new NodeMeasure();
        measure.setName("Measure A");
        measure.setNodeBusinessId(business.getId());
        measure.setTrackingId("test");
        measure.setMeasureLevelCode("test");
        measure.setNodeInitiativeId(initiative.getId());
        measure.setIsActive(true);
        measure.setRegId("test");
        nodeMeasureRepository.save(measure);

        MvcResult result = mockMvc.perform(get("/v2/nodes/tree").param("businessId", business.getId().toString()))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.root.id").value(business.getId()))
                .andExpect(jsonPath("$.data.root.nodeType").value("business"))
                .andExpect(jsonPath("$..id", hasItem(rootFolder.getId().intValue())))
                .andExpect(jsonPath("$..id", hasItem(childFolder.getId().intValue())))
                .andExpect(jsonPath("$..id", hasItem(module.getId().intValue())))
                .andExpect(jsonPath("$..id", hasItem(workstream.getId().intValue())))
                .andExpect(jsonPath("$..id", hasItem(project.getId().intValue())))
                .andExpect(jsonPath("$..id", hasItem(initiative.getId().intValue())))
                .andExpect(jsonPath("$..nodeType", hasItem("folder")))
                .andExpect(jsonPath("$..nodeType", hasItem("module")))
                .andExpect(jsonPath("$..nodeType", hasItem("workstream")))
                .andExpect(jsonPath("$..nodeType", hasItem("project")))
                .andExpect(jsonPath("$..nodeType", hasItem("initiative")))
                .andExpect(jsonPath("$..nodeType", hasItem("measure")))
                .andReturn();

        JsonNode rootJson = objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data")
                .path("root");
        NodeTreeNodeDto root = objectMapper.treeToValue(rootJson, NodeTreeNodeDto.class);

        Map<Long, String> parentTypeById = new HashMap<>();
        collectParentTypes(root, parentTypeById);

        assertParentType(parentTypeById, module.getId(), "folder");
        assertParentType(parentTypeById, workstream.getId(), "module");
        assertParentType(parentTypeById, project.getId(), "workstream");
        assertParentType(parentTypeById, initiative.getId(), "project");
        assertParentType(parentTypeById, measure.getId(), "initiative");
    }

    private void collectParentTypes(NodeTreeNodeDto node, Map<Long, String> parentTypeById) {
        if (node.getChildren() == null || node.getChildren().isEmpty()) {
            return;
        }
        for (NodeTreeNodeDto child : node.getChildren()) {
            parentTypeById.put(child.getId(), node.getNodeType());
            collectParentTypes(child, parentTypeById);
        }
    }

    private void assertParentType(Map<Long, String> parentTypeById, Long nodeId, String expectedParentType) {
        String parentType = parentTypeById.get(nodeId);
        if (!expectedParentType.equals(parentType)) {
            throw new AssertionError("Expected parent type " + expectedParentType + " for node " + nodeId
                    + " but was " + parentType);
        }
    }
}
