package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeMoveCommand;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeMoveNameCheckPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeMoveNodeQueryPort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureImpactQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureMoveHistorySaveUseCase;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NodeMoveServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long BUSINESS_ID = 10L;
    private static final Long NODE_ID = 50L;
    private static final Long TARGET_ID = 99L;

    @InjectMocks
    private NodeMoveService nodeMoveService;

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

    @BeforeEach
    void setUp() {
        given(userExistenceUseCase.findById(USER_ID)).willReturn(Optional.of(new User()));
        given(userBusinessRoleQueryUseCase.isSystemAdmin(USER_ID)).willReturn(false);
        given(userBusinessRoleQueryUseCase.findRoleCode(USER_ID, BUSINESS_ID))
                .willReturn(Optional.of(Role.PMO.getCode()));
    }

    @Test
    @DisplayName("Module 이동 시 folder 하위에서 business 직속으로 옮기고 이름이 중복되지 않으면 성공한다")
    void moveModuleToBusiness_success() {
        try (MockedStatic<ContextInfoUtil> contextInfoUtil = mockStatic(ContextInfoUtil.class)) {
            // Given
            contextInfoUtil.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(USER_ID);
            NodeModule module = mockModule(NODE_ID, BUSINESS_ID, 30L);
            NodeBusiness business = mockBusiness(BUSINESS_ID);
            given(nodeMoveNodeQueryPort.findModuleById(NODE_ID)).willReturn(Optional.of(module));
            given(nodeMoveNodeQueryPort.findBusinessById(BUSINESS_ID)).willReturn(Optional.of(business));
            given(nodeMoveNameCheckPort.existsModuleNameByBusinessId(BUSINESS_ID, module.getName(), NODE_ID))
                    .willReturn(false);

            // When Then
            assertThatCode(() -> nodeMoveService.move(moveCommand(NodeType.MODULE, NodeType.BUSINESS, BUSINESS_ID)))
                    .doesNotThrowAnyException();
            verify(module).moveToBusiness(any(), any());
        }
    }

    @Test
    @DisplayName("Module 이동 시 대상 business 아래 이름이 중복되면 예외를 던진다")
    void moveModuleToBusiness_duplicateName_throws() {
        try (MockedStatic<ContextInfoUtil> contextInfoUtil = mockStatic(ContextInfoUtil.class)) {
            // Given
            contextInfoUtil.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(USER_ID);
            NodeModule module = mockModule(NODE_ID, BUSINESS_ID, 30L);
            NodeBusiness business = mockBusiness(BUSINESS_ID);
            given(nodeMoveNodeQueryPort.findModuleById(NODE_ID)).willReturn(Optional.of(module));
            given(nodeMoveNodeQueryPort.findBusinessById(BUSINESS_ID)).willReturn(Optional.of(business));
            given(nodeMoveNameCheckPort.existsModuleNameByBusinessId(BUSINESS_ID, module.getName(), NODE_ID))
                    .willReturn(true);

            // When Then
            assertThatThrownBy(() -> nodeMoveService.move(moveCommand(NodeType.MODULE, NodeType.BUSINESS, BUSINESS_ID)))
                    .isInstanceOfSatisfying(CustomApiException.class,
                            exception -> assertThat(exception.getErrorCode()).isEqualTo(BaseErrorCode.NODE_MOVE_DUPLICATE_NAME));
        }
    }


    @Test
    @DisplayName("Module 이동 시 business 직속에서 folder 하위로 옮기고 이름이 중복되지 않으면 성공한다")
    void moveModuleToFolder_success() {
        try (MockedStatic<ContextInfoUtil> contextInfoUtil = mockStatic(ContextInfoUtil.class)) {
            // Given
            contextInfoUtil.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(USER_ID);
            NodeModule module = mockModule(NODE_ID, BUSINESS_ID, null);
            NodeFolder folder = mockFolder(TARGET_ID, BUSINESS_ID);
            given(nodeMoveNodeQueryPort.findModuleById(NODE_ID)).willReturn(Optional.of(module));
            given(nodeMoveNodeQueryPort.findFolderById(TARGET_ID)).willReturn(Optional.of(folder));
            given(nodeMoveNameCheckPort.existsModuleNameByFolderId(TARGET_ID, module.getName(), NODE_ID))
                    .willReturn(false);

            // When Then
            assertThatCode(() -> nodeMoveService.move(moveCommand(NodeType.MODULE, NodeType.FOLDER, TARGET_ID)))
                    .doesNotThrowAnyException();
            verify(module).moveToFolder(eq(TARGET_ID), any(), any());
        }
    }

    private NodeMoveCommand moveCommand(NodeType nodeType, NodeType toParentType, Long toParentId) {
        return NodeMoveCommand.builder()
                .businessId(BUSINESS_ID)
                .nodeType(nodeType)
                .nodeId(NODE_ID)
                .toParentType(toParentType)
                .toParentId(toParentId)
                .build();
    }

    private NodeModule mockModule(Long id, Long businessId, Long folderId) {
        NodeModule module = mock(NodeModule.class);
        given(module.getId()).willReturn(id);
        given(module.getNodeBusinessId()).willReturn(businessId);
        given(module.getNodeFolderId()).willReturn(folderId);
        given(module.getName()).willReturn("테스트모듈");
        given(module.getIsActive()).willReturn(true);
        given(module.getIsTmp()).willReturn(false);
        return module;
    }

    private NodeWorkstream mockWorkstream(Long id, Long businessId, Long moduleId) {
        NodeWorkstream workstream = mock(NodeWorkstream.class);
        given(workstream.getId()).willReturn(id);
        given(workstream.getNodeBusinessId()).willReturn(businessId);
        given(workstream.getNodeModuleId()).willReturn(moduleId);
        given(workstream.getName()).willReturn("테스트워크스트림");
        given(workstream.getIsActive()).willReturn(true);
        given(workstream.getIsTmp()).willReturn(false);
        return workstream;
    }

    private NodeBusiness mockBusiness(Long id) {
        NodeBusiness business = new NodeBusiness();
        business.setId(id);
        business.setIsActive(true);
        return business;
    }

    private NodeFolder mockFolder(Long id, Long businessId) {
        NodeFolder folder = new NodeFolder();
        folder.setId(id);
        folder.setNodeBusinessId(businessId);
        folder.setIsActive(true);
        return folder;
    }
}
