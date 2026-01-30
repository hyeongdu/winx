package com.lge.winx.biz.biztree.api;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import com.lge.winx.biz.biznodes.api.NodeController;
import com.lge.winx.biz.biznodes.api.dto.NodeTreeResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeTreeNodeDto;
import com.lge.winx.biz.biznodes.application.port.NodeTreeQueryUseCase;

@WebMvcTest(NodeController.class)
class NodeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NodeTreeQueryUseCase nodeTreeQueryUseCase;

    @Test
    @DisplayName("GET /v1/nodes/tree?businessId=1 returns tree")
    void getNodeTree_returnsTree() throws Exception {
        NodeTreeNodeDto root = NodeTreeNodeDto.of(1L, "business", "Biz");
        NodeTreeNodeDto child = NodeTreeNodeDto.of(10L, "folder", "Folder A");
        root.getChildren().add(child);

        NodeTreeResponse dto = new NodeTreeResponse();
        dto.setRoot(root);

        when(nodeTreeQueryUseCase.getTree(eq(1L))).thenReturn(dto);

        mockMvc.perform(get("/v1/nodes/tree").param("businessId", "1"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.root.id").value(1))
                .andExpect(jsonPath("$.data.root.nodeType").value("business"))
                .andExpect(jsonPath("$.data.root.children[0].id").value(10))
                .andExpect(jsonPath("$.data.root.children[0].nodeType").value("folder"));

        verify(nodeTreeQueryUseCase).getTree(1L);
    }

    @Test
    @DisplayName("GET /v1/nodes/tree without businessId returns 400")
    void getNodeTree_missingBusinessId_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/v1/nodes/tree"))
                .andExpect(status().isBadRequest());
    }
}
