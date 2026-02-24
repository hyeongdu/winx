package com.lge.winx.biz.biznodes.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeMoveCommand;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.port.NodeMovePort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureMoveHistorySaveUseCase;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class NodeMoveServiceTest {

    @Mock
    private NodeMovePort nodeMovePort;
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
        admin.setId(100L);
        admin.setIsAdmin(true);
        when(userExistenceUseCase.findById(100L)).thenReturn(Optional.of(admin));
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
        when(nodeMovePort.findModuleById(11L)).thenReturn(Optional.of(module));
        when(nodeMovePort.findFolderById(20L)).thenReturn(Optional.of(folder));
        when(nodeMovePort.existsModuleNameByFolderId(20L, "M-1", 11L)).thenReturn(false);

        nodeMoveService.move(new NodeMoveCommand(1L, NodeType.MODULE, 11L, NodeType.FOLDER, 20L));

        verify(module).moveToFolder(anyLong(), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void moveModule_sameFolder_noop() {
        NodeModule module = org.mockito.Mockito.mock(NodeModule.class);
        NodeFolder folder = new NodeFolder();
        folder.setId(20L);
        folder.setNodeBusinessId(1L);
        folder.setIsActive(true);

        when(module.getNodeBusinessId()).thenReturn(1L);
        when(module.getIsActive()).thenReturn(true);
        when(module.getIsTmp()).thenReturn(false);
        when(module.getNodeFolderId()).thenReturn(20L);
        when(nodeMovePort.findModuleById(11L)).thenReturn(Optional.of(module));
        when(nodeMovePort.findFolderById(20L)).thenReturn(Optional.of(folder));

        nodeMoveService.move(new NodeMoveCommand(1L, NodeType.MODULE, 11L, NodeType.FOLDER, 20L));

        verify(module, never()).moveToFolder(anyLong(), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void moveTmpSource_throws() {
        NodeModule module = org.mockito.Mockito.mock(NodeModule.class);
        when(module.getNodeBusinessId()).thenReturn(1L);
        when(module.getIsActive()).thenReturn(true);
        when(module.getIsTmp()).thenReturn(true);
        when(nodeMovePort.findModuleById(11L)).thenReturn(Optional.of(module));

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
}
