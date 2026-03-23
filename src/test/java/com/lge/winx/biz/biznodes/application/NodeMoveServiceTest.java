package com.lge.winx.biz.biznodes.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeMoveCommand;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeMoveNameCheckPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeMoveNodeQueryPort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureImpactQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureMoveHistorySaveUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class NodeMoveServiceTest {

    @Mock
    private NodeMoveNodeQueryPort nodeMoveNodeQueryPort;
    @Mock
    private NodeMoveNameCheckPort nodeMoveNameCheckPort;
    @Mock
    private MeasureImpactQueryUseCase measureImpactQueryUseCase;
    @Mock
    private MeasureMoveHistorySaveUseCase measureMoveHistorySaveUseCase;
    @Mock
    private UserExistenceUseCase userExistenceUseCase;
    @Mock
    private UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;

    @InjectMocks
    private NodeMoveService nodeMoveService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("100", "N/A", Collections.emptyList()));

        User admin = new User();
        admin.setIfUserId(100L);
        when(userExistenceUseCase.findById(100L)).thenReturn(Optional.of(admin));
        when(userBusinessRoleQueryUseCase.isSystemAdmin(100L)).thenReturn(true);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void moveModule_toFolder_success() {
        NodeModule module = org.mockito.Mockito.mock(NodeModule.class);
        NodeFolder folder = new NodeFolder();
        folder.setId(20L);
        folder.setNodeBusinessId(1L);
        folder.setIsActive(true);

        when(module.getNodeBusinessId()).thenReturn(1L);
        when(module.getIsActive()).thenReturn(true);
        when(module.getIsTmp()).thenReturn(false);
        when(module.getNodeFolderId()).thenReturn(10L);
        when(module.getName()).thenReturn("M-1");
        when(module.getId()).thenReturn(11L);
        when(nodeMoveNodeQueryPort.findModuleById(11L)).thenReturn(Optional.of(module));
        when(nodeMoveNodeQueryPort.findFolderById(20L)).thenReturn(Optional.of(folder));
        when(nodeMoveNameCheckPort.existsModuleNameByFolderId(20L, "M-1", 11L)).thenReturn(false);

        nodeMoveService.move(new NodeMoveCommand(1L, NodeType.MODULE, 11L, NodeType.FOLDER, 20L));

        verify(module).moveToFolder(anyLong(), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void moveModule_sameFolder_noop() {
        NodeModule module = org.mockito.Mockito.mock(NodeModule.class);

        when(module.getNodeBusinessId()).thenReturn(1L);
        when(module.getIsActive()).thenReturn(true);
        when(module.getIsTmp()).thenReturn(false);
        when(module.getNodeFolderId()).thenReturn(20L);
        when(nodeMoveNodeQueryPort.findModuleById(11L)).thenReturn(Optional.of(module));

        nodeMoveService.move(new NodeMoveCommand(1L, NodeType.MODULE, 11L, NodeType.FOLDER, 20L));

        verify(module, never()).moveToFolder(anyLong(), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void moveTmpSource_throws() {
        NodeModule module = org.mockito.Mockito.mock(NodeModule.class);
        when(module.getNodeBusinessId()).thenReturn(1L);
        when(module.getIsActive()).thenReturn(true);
        when(module.getIsTmp()).thenReturn(true);
        when(nodeMoveNodeQueryPort.findModuleById(11L)).thenReturn(Optional.of(module));

        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> nodeMoveService.move(new NodeMoveCommand(1L, NodeType.MODULE, 11L, NodeType.FOLDER, 20L)));
        assertEquals(BaseErrorCode.NODE_MOVE_TMP_NOT_ALLOWED, ex.getErrorCode());
    }

    @Test
    void moveProject_invalidParentType_throws() {
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> nodeMoveService.move(new NodeMoveCommand(1L, NodeType.PROJECT, 11L, NodeType.MODULE, 20L)));
        assertEquals(BaseErrorCode.NODE_MOVE_INVALID_PARENT_TYPE, ex.getErrorCode());
    }

    @Test
    void moveWorkstream_moduleChanged_savesHistoriesByImpactedCount() {
        NodeWorkstream workstream = org.mockito.Mockito.mock(NodeWorkstream.class);
        NodeModule targetModule = org.mockito.Mockito.mock(NodeModule.class);

        when(workstream.getId()).thenReturn(10L);
        when(workstream.getNodeBusinessId()).thenReturn(1L);
        when(workstream.getIsActive()).thenReturn(true);
        when(workstream.getIsTmp()).thenReturn(false);
        when(workstream.getNodeModuleId()).thenReturn(100L);
        when(workstream.getName()).thenReturn("WS-1");

        when(targetModule.getNodeBusinessId()).thenReturn(1L);
        when(targetModule.getIsActive()).thenReturn(true);

        when(nodeMoveNodeQueryPort.findWorkstreamById(10L)).thenReturn(Optional.of(workstream));
        when(nodeMoveNodeQueryPort.findModuleById(200L)).thenReturn(Optional.of(targetModule));
        when(nodeMoveNameCheckPort.existsWorkstreamNameByModuleId(200L, "WS-1", 10L)).thenReturn(false);

        List<NodeMeasure> measures = List.of(measure(1L, 1L, 111L), measure(2L, 1L, 112L));
        when(measureImpactQueryUseCase.findActiveMeasuresByWorkstreamId(10L)).thenReturn(measures);

        nodeMoveService.move(new NodeMoveCommand(1L, NodeType.WORKSTREAM, 10L, NodeType.MODULE, 200L));

        ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
        verify(measureMoveHistorySaveUseCase).saveMoveHistories(captor.capture(), anyString());
        assertEquals(2, captor.getValue().size());
    }

    @Test
    void moveWorkstream_toTmpModule_throws() {
        NodeWorkstream workstream = org.mockito.Mockito.mock(NodeWorkstream.class);
        NodeModule targetModule = org.mockito.Mockito.mock(NodeModule.class);

        when(workstream.getNodeBusinessId()).thenReturn(1L);
        when(workstream.getIsActive()).thenReturn(true);
        when(workstream.getIsTmp()).thenReturn(false);
        when(workstream.getNodeModuleId()).thenReturn(100L);
        when(nodeMoveNodeQueryPort.findWorkstreamById(10L)).thenReturn(Optional.of(workstream));

        when(targetModule.getNodeBusinessId()).thenReturn(1L);
        when(targetModule.getIsActive()).thenReturn(true);
        when(targetModule.getIsTmp()).thenReturn(true);
        when(nodeMoveNodeQueryPort.findModuleById(200L)).thenReturn(Optional.of(targetModule));

        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> nodeMoveService.move(new NodeMoveCommand(1L, NodeType.WORKSTREAM, 10L, NodeType.MODULE, 200L)));
        assertEquals(BaseErrorCode.NODE_MOVE_TMP_NOT_ALLOWED, ex.getErrorCode());
    }

    @Test
    void moveProject_moduleChanged_savesHistoriesByImpactedCount() {
        NodeProject project = org.mockito.Mockito.mock(NodeProject.class);
        NodeWorkstream targetWorkstream = org.mockito.Mockito.mock(NodeWorkstream.class);

        when(project.getId()).thenReturn(20L);
        when(project.getNodeBusinessId()).thenReturn(1L);
        when(project.getIsActive()).thenReturn(true);
        when(project.getIsTmp()).thenReturn(false);
        when(project.getNodeWorkstreamId()).thenReturn(300L);
        when(project.getName()).thenReturn("P-1");

        when(targetWorkstream.getNodeBusinessId()).thenReturn(1L);
        when(targetWorkstream.getIsActive()).thenReturn(true);
        when(targetWorkstream.getNodeModuleId()).thenReturn(500L);

        when(nodeMoveNodeQueryPort.findProjectById(20L)).thenReturn(Optional.of(project));
        when(nodeMoveNodeQueryPort.findWorkstreamById(400L)).thenReturn(Optional.of(targetWorkstream));
        when(nodeMoveNodeQueryPort.findModuleIdByWorkstreamId(300L)).thenReturn(301L);
        when(nodeMoveNameCheckPort.existsProjectNameByWorkstreamId(400L, "P-1", 20L)).thenReturn(false);

        List<NodeMeasure> measures = List.of(measure(11L, 1L, 211L), measure(12L, 1L, 212L), measure(13L, 1L, 213L));
        when(measureImpactQueryUseCase.findActiveMeasuresByProjectId(20L)).thenReturn(measures);

        nodeMoveService.move(new NodeMoveCommand(1L, NodeType.PROJECT, 20L, NodeType.WORKSTREAM, 400L));

        ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
        verify(measureMoveHistorySaveUseCase).saveMoveHistories(captor.capture(), anyString());
        assertEquals(3, captor.getValue().size());
    }

    @Test
    void moveInitiative_toProject_moduleChanged_savesHistoriesByImpactedCount() {
        NodeInitiative initiative = org.mockito.Mockito.mock(NodeInitiative.class);
        NodeProject targetProject = org.mockito.Mockito.mock(NodeProject.class);

        when(initiative.getId()).thenReturn(30L);
        when(initiative.getNodeBusinessId()).thenReturn(1L);
        when(initiative.getIsActive()).thenReturn(true);
        when(initiative.getIsTmp()).thenReturn(false);
        when(initiative.getNodeProjectId()).thenReturn(301L);
        when(initiative.getName()).thenReturn("I-1");

        when(targetProject.getNodeBusinessId()).thenReturn(1L);
        when(targetProject.getIsActive()).thenReturn(true);
        when(targetProject.getNodeWorkstreamId()).thenReturn(901L);

        when(nodeMoveNodeQueryPort.findInitiativeById(30L)).thenReturn(Optional.of(initiative));
        when(nodeMoveNodeQueryPort.findProjectById(302L)).thenReturn(Optional.of(targetProject));
        when(nodeMoveNodeQueryPort.findModuleIdByInitiativeId(30L)).thenReturn(701L);
        when(nodeMoveNodeQueryPort.findModuleIdByWorkstreamId(901L)).thenReturn(702L);
        when(nodeMoveNameCheckPort.existsInitiativeNameByProjectId(302L, "I-1", 30L)).thenReturn(false);

        List<NodeMeasure> measures = List.of(measure(21L, 1L, 30L), measure(22L, 1L, 30L));
        when(measureImpactQueryUseCase.findActiveMeasuresByInitiativeId(30L)).thenReturn(measures);

        nodeMoveService.move(new NodeMoveCommand(1L, NodeType.INITIATIVE, 30L, NodeType.PROJECT, 302L));

        ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
        verify(measureMoveHistorySaveUseCase).saveMoveHistories(captor.capture(), anyString());
        assertEquals(2, captor.getValue().size());
    }

    @Test
    void moveMeasure_toInitiative_staffingInherited_savesMoveAndStaffingHistories() {
        NodeMeasure measure = measure(41L, 1L, 4101L);
        measure.setName("M-41");
        measure.setIsActive(true);

        NodeInitiative targetInitiative = org.mockito.Mockito.mock(NodeInitiative.class);
        when(targetInitiative.getId()).thenReturn(4201L);
        when(targetInitiative.getNodeBusinessId()).thenReturn(1L);
        when(targetInitiative.getIsActive()).thenReturn(true);
        when(targetInitiative.getPmoId()).thenReturn(11L);
        when(targetInitiative.getModuleLeaderId()).thenReturn(12L);
        when(targetInitiative.getModuleControllerId()).thenReturn(13L);
        when(targetInitiative.getBoardCoachId()).thenReturn(14L);

        when(measureImpactQueryUseCase.findMeasureById(41L)).thenReturn(Optional.of(measure));
        when(nodeMoveNodeQueryPort.findInitiativeById(4201L)).thenReturn(Optional.of(targetInitiative));
        when(nodeMoveNodeQueryPort.findModuleIdByInitiativeId(4101L)).thenReturn(801L);
        when(nodeMoveNodeQueryPort.findModuleIdByInitiativeId(4201L)).thenReturn(802L);
        when(nodeMoveNameCheckPort.existsMeasureNameByInitiativeId(4201L, "M-41", 41L)).thenReturn(false);

        nodeMoveService.move(new NodeMoveCommand(1L, NodeType.MEASURE, 41L, NodeType.INITIATIVE, 4201L));

        ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
        verify(measureMoveHistorySaveUseCase).saveMoveHistories(captor.capture(), anyString());
        assertEquals(2, captor.getValue().size());
    }

    @Test
    void moveMeasure_toInitiative_existingStaffing_savesOnlyMoveHistory() {
        NodeMeasure measure = measure(42L, 1L, 4102L);
        measure.setName("M-42");
        measure.setIsActive(true);
        measure.setPmoId(21L);
        measure.setModuleLeaderId(22L);
        measure.setModuleControllerId(23L);
        measure.setBoardCoachId(24L);

        NodeInitiative targetInitiative = org.mockito.Mockito.mock(NodeInitiative.class);
        when(targetInitiative.getId()).thenReturn(4202L);
        when(targetInitiative.getNodeBusinessId()).thenReturn(1L);
        when(targetInitiative.getIsActive()).thenReturn(true);

        when(measureImpactQueryUseCase.findMeasureById(42L)).thenReturn(Optional.of(measure));
        when(nodeMoveNodeQueryPort.findInitiativeById(4202L)).thenReturn(Optional.of(targetInitiative));
        when(nodeMoveNodeQueryPort.findModuleIdByInitiativeId(4102L)).thenReturn(901L);
        when(nodeMoveNodeQueryPort.findModuleIdByInitiativeId(4202L)).thenReturn(902L);
        when(nodeMoveNameCheckPort.existsMeasureNameByInitiativeId(4202L, "M-42", 42L)).thenReturn(false);

        nodeMoveService.move(new NodeMoveCommand(1L, NodeType.MEASURE, 42L, NodeType.INITIATIVE, 4202L));

        ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
        verify(measureMoveHistorySaveUseCase).saveMoveHistories(captor.capture(), anyString());
        assertEquals(1, captor.getValue().size());
    }

    @Test
    void moveProject_sameModule_doesNotSaveHistory() {
        NodeProject project = org.mockito.Mockito.mock(NodeProject.class);
        NodeWorkstream targetWorkstream = org.mockito.Mockito.mock(NodeWorkstream.class);

        when(project.getId()).thenReturn(50L);
        when(project.getNodeBusinessId()).thenReturn(1L);
        when(project.getIsActive()).thenReturn(true);
        when(project.getIsTmp()).thenReturn(false);
        when(project.getNodeWorkstreamId()).thenReturn(510L);
        when(project.getName()).thenReturn("P-50");

        when(targetWorkstream.getNodeBusinessId()).thenReturn(1L);
        when(targetWorkstream.getIsActive()).thenReturn(true);
        when(targetWorkstream.getNodeModuleId()).thenReturn(900L);

        when(nodeMoveNodeQueryPort.findProjectById(50L)).thenReturn(Optional.of(project));
        when(nodeMoveNodeQueryPort.findWorkstreamById(520L)).thenReturn(Optional.of(targetWorkstream));
        when(nodeMoveNodeQueryPort.findModuleIdByWorkstreamId(510L)).thenReturn(900L);
        when(nodeMoveNameCheckPort.existsProjectNameByWorkstreamId(520L, "P-50", 50L)).thenReturn(false);

        nodeMoveService.move(new NodeMoveCommand(1L, NodeType.PROJECT, 50L, NodeType.WORKSTREAM, 520L));

        verify(measureMoveHistorySaveUseCase, never()).saveMoveHistories(anyList(), anyString());
    }

    private NodeMeasure measure(Long id, Long businessId, Long initiativeId) {
        NodeMeasure measure = new NodeMeasure();
        measure.setId(id);
        measure.setNodeBusinessId(businessId);
        measure.setNodeInitiativeId(initiativeId);
        measure.setIsActive(true);
        return measure;
    }
}
