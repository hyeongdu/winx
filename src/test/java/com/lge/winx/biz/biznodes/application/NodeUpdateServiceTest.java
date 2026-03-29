package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeUpdateResult;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.port.NodeUpdatePort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureNameUpdateUseCase;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NodeUpdateServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long BUSINESS_ID = 10L;
    private static final Long NODE_ID = 50L;

    @InjectMocks
    private NodeUpdateService nodeUpdateService;

    @Mock
    private NodeUpdatePort nodeUpdatePort;
    @Mock
    private UserExistenceUseCase userExistenceUseCase;
    @Mock
    private UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;
    @Mock
    private MeasureNameUpdateUseCase measureNameUpdateUseCase;

    private void stubAuthorizedUser() {
        given(userExistenceUseCase.findById(USER_ID)).willReturn(Optional.of(new User()));
        given(userBusinessRoleQueryUseCase.isSystemAdmin(USER_ID)).willReturn(false);
        given(userBusinessRoleQueryUseCase.findRoleCode(USER_ID, BUSINESS_ID))
                .willReturn(Optional.of(Role.PMO.getCode()));
    }

    @Test
    @DisplayName("Module 이름 수정 시 business 직속에서 이름이 중복되지 않으면 수정한다")
    void updateModuleUnderBusiness_success() {
        try (MockedStatic<ContextInfoUtil> contextInfoUtil = mockStatic(ContextInfoUtil.class)) {
            // Given
            stubAuthorizedUser();
            contextInfoUtil.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(USER_ID);
            NodeModule module = mockModule(BUSINESS_ID, null);
            given(nodeUpdatePort.findModuleById(NODE_ID)).willReturn(Optional.of(module));
            given(nodeUpdatePort.existsModuleNameByBusinessId(BUSINESS_ID, "새이름", NODE_ID)).willReturn(false);

            // When
            NodeUpdateResult result = nodeUpdateService.update(updateCommand("새이름"));

            // Then
            assertThat(result.getName()).isEqualTo("새이름");
            verify(nodeUpdatePort).existsModuleNameByBusinessId(BUSINESS_ID, "새이름", NODE_ID);
        }
    }

    @Test
    @DisplayName("Module 이름 수정 시 business 직속에서 이름이 중복되면 예외를 던진다")
    void updateModuleUnderBusiness_duplicateName_throws() {
        try (MockedStatic<ContextInfoUtil> contextInfoUtil = mockStatic(ContextInfoUtil.class)) {
            // Given
            stubAuthorizedUser();
            contextInfoUtil.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(USER_ID);
            NodeModule module = mockModule(BUSINESS_ID, null);
            given(nodeUpdatePort.findModuleById(NODE_ID)).willReturn(Optional.of(module));
            given(nodeUpdatePort.existsModuleNameByBusinessId(BUSINESS_ID, "새이름", NODE_ID)).willReturn(true);

            // When Then
            assertThatThrownBy(() -> nodeUpdateService.update(updateCommand("새이름")))
                    .isInstanceOfSatisfying(CustomApiException.class,
                            exception -> assertThat(exception.getErrorCode()).isEqualTo(BaseErrorCode.NODE_UPDATE_DUPLICATE_NAME));
        }
    }

    @Test
    @DisplayName("Node 이름 수정 시 이름이 비어 있으면 예외를 던진다")
    void updateNode_whenNameBlank_throws() {
        // Given
        NodeUpdateCommand command = updateCommand("   ");

        // When Then
        assertThatThrownBy(() -> nodeUpdateService.update(command))
                .isInstanceOfSatisfying(CustomApiException.class,
                        exception -> assertThat(exception.getErrorCode()).isEqualTo(BaseErrorCode.INVALID_REQUEST));
    }

    @Test
    @DisplayName("Module 이름 수정 시 자기 자신과 같은 이름이면 중복으로 보지 않는다")
    void updateModuleSameName_success() {
        try (MockedStatic<ContextInfoUtil> contextInfoUtil = mockStatic(ContextInfoUtil.class)) {
            // Given
            stubAuthorizedUser();
            contextInfoUtil.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(USER_ID);
            NodeModule module = mockModule(BUSINESS_ID, null);
            given(nodeUpdatePort.findModuleById(NODE_ID)).willReturn(Optional.of(module));
            given(nodeUpdatePort.existsModuleNameByBusinessId(BUSINESS_ID, "기존이름", NODE_ID)).willReturn(false);

            // When
            NodeUpdateResult result = nodeUpdateService.update(updateCommand("기존이름"));

            // Then
            assertThat(result.getName()).isEqualTo("기존이름");
        }
    }

    private NodeUpdateCommand updateCommand(String name) {
        return NodeUpdateCommand.builder()
                .id(NODE_ID)
                .type(NodeType.MODULE)
                .businessId(BUSINESS_ID)
                .name(name)
                .build();
    }

    private NodeModule mockModule(Long businessId, Long folderId) {
        NodeModule module = mock(NodeModule.class);
        given(module.getId()).willReturn(NODE_ID);
        given(module.getNodeBusinessId()).willReturn(businessId);
        given(module.getNodeFolderId()).willReturn(folderId);
        return module;
    }
}
