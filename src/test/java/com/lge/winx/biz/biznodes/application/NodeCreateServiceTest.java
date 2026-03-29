package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.access.application.port.CandidateQueryUseCase;
import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.access.enums.CandidateType;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateResult;
import com.lge.winx.biz.biznodes.application.port.shared.InitiativeContextQueryUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.port.NodeCreatePort;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureCommandUseCase;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NodeCreateServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long BUSINESS_ID = 10L;
    private static final Long SAVED_ID = 99L;

    @InjectMocks
    private NodeCreateService nodeCreateService;

    @Mock
    private NodeCreatePort nodeCreatePort;
    @Mock
    private UserExistenceUseCase userExistenceUseCase;
    @Mock
    private UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;
    @Mock
    private CandidateQueryUseCase candidateQueryUseCase;
    @Mock
    private NodeMeasureCommandUseCase nodeMeasureCommandUseCase;
    @Mock
    private InitiativeContextQueryUseCase initiativeContextQueryUseCase;

    @BeforeEach
    void setUp() {
        given(userExistenceUseCase.findById(USER_ID)).willReturn(Optional.of(new User()));
        given(userBusinessRoleQueryUseCase.isSystemAdmin(USER_ID)).willReturn(false);
        given(userBusinessRoleQueryUseCase.findRoleCode(USER_ID, BUSINESS_ID))
                .willReturn(Optional.of(Role.PMO.getCode()));
        given(candidateQueryUseCase.isEligibleForStaffing(anyLong(), eq(BUSINESS_ID), any(CandidateType.class)))
                .willReturn(true);
    }

    @Test
    @DisplayName("Module 생성 시 business 직속이고 이름이 중복되지 않으면 생성한다")
    void createModuleUnderBusiness_success() {
        try (MockedStatic<ContextInfoUtil> contextInfoUtil = mockStatic(ContextInfoUtil.class)) {
            // Given
            contextInfoUtil.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(USER_ID);
            NodeCreateCommand command = moduleCommand(NodeType.BUSINESS, BUSINESS_ID, "테스트모듈");
            given(nodeCreatePort.existsModuleNameByBusinessId(BUSINESS_ID, command.getName())).willReturn(false);
            given(nodeCreatePort.saveModule(any())).willReturn(SAVED_ID);

            // When
            NodeCreateResult result = nodeCreateService.create(command);

            // Then
            assertThat(result.getId()).isEqualTo(SAVED_ID);
            assertThat(result.getType()).isEqualTo(NodeType.MODULE);
            assertThat(result.getName()).isEqualTo("테스트모듈");
            verify(nodeCreatePort).saveModule(any());
        }
    }

    @Test
    @DisplayName("Module 생성 시 business 직속에서 이름이 중복되면 예외를 던진다")
    void createModuleUnderBusiness_duplicateName_throws() {
        try (MockedStatic<ContextInfoUtil> contextInfoUtil = mockStatic(ContextInfoUtil.class)) {
            // Given
            contextInfoUtil.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(USER_ID);
            NodeCreateCommand command = moduleCommand(NodeType.BUSINESS, BUSINESS_ID, "테스트모듈");
            given(nodeCreatePort.existsModuleNameByBusinessId(BUSINESS_ID, command.getName())).willReturn(true);

            // When Then
            assertThatThrownBy(() -> nodeCreateService.create(command))
                    .isInstanceOfSatisfying(CustomApiException.class,
                            exception -> assertThat(exception.getErrorCode()).isEqualTo(BaseErrorCode.NODE_CREATE_DUPLICATE_NAME));
            verify(nodeCreatePort, never()).saveModule(any());
        }
    }

    @Test
    @DisplayName("Module 생성 시 folder 하위이고 이름이 중복되지 않으면 생성한다")
    void createModuleUnderFolder_success() {
        try (MockedStatic<ContextInfoUtil> contextInfoUtil = mockStatic(ContextInfoUtil.class)) {
            // Given
            contextInfoUtil.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(USER_ID);
            Long folderId = 30L;
            NodeCreateCommand command = moduleCommand(NodeType.FOLDER, folderId, "테스트모듈");
            given(nodeCreatePort.findFolder(folderId)).willReturn(Optional.of(mockFolder(folderId, BUSINESS_ID)));
            given(nodeCreatePort.existsModuleNameByFolderId(folderId, command.getName())).willReturn(false);
            given(nodeCreatePort.saveModule(any())).willReturn(SAVED_ID);

            // When
            NodeCreateResult result = nodeCreateService.create(command);

            // Then
            assertThat(result.getId()).isEqualTo(SAVED_ID);
            verify(nodeCreatePort).existsModuleNameByFolderId(folderId, command.getName());
        }
    }

    private NodeCreateCommand moduleCommand(NodeType parentType, Long parentId, String name) {
        return NodeCreateCommand.builder()
                .type(NodeType.MODULE)
                .name(name)
                .businessId(BUSINESS_ID)
                .parentType(parentType)
                .parentId(parentId)
                .pmoId(1L)
                .moduleLeaderId(2L)
                .moduleControllerId(3L)
                .boardCoachId(4L)
                .build();
    }

    private NodeFolder mockFolder(Long id, Long businessId) {
        NodeFolder folder = new NodeFolder();
        folder.setId(id);
        folder.setNodeBusinessId(businessId);
        return folder;
    }
}
