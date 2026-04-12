package com.lge.winx.biz.biznodes.application;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodePermanentDeleteCommand;
import com.lge.winx.biz.biznodes.domain.NodeDeleteTableCode;
import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistory;
import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistoryDetail;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.port.NodeDeleteHistoryPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeDeleteQueryPort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureDeleteUseCase;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class NodePermanentDeleteServiceTest {

    @InjectMocks
    private NodePermanentDeleteService nodePermanentDeleteService;

    @Mock
    private NodeDeleteHistoryPort nodeDeleteHistoryPort;

    @Mock
    private NodeDeleteQueryPort nodeDeleteQueryPort;

    @Mock
    private MeasureDeleteUseCase measureDeleteUseCase;

    @Mock
    private UserExistenceUseCase userExistenceUseCase;

    private org.mockito.MockedStatic<com.lge.winx.shared.contextinfo.ContextInfoUtil> contextInfoUtilMock;

    @BeforeEach
    void setUp() {
        contextInfoUtilMock = org.mockito.Mockito.mockStatic(com.lge.winx.shared.contextinfo.ContextInfoUtil.class);
        contextInfoUtilMock.when(com.lge.winx.shared.contextinfo.ContextInfoUtil::getContextMemberNoToLong).thenReturn(1L);
    }

    @AfterEach
    void tearDown() {
        if (contextInfoUtilMock != null) {
            contextInfoUtilMock.close();
        }
    }

    @Test
    @DisplayName("영구삭제 성공: 하위 미복구 노드가 없는 경우 정상 삭제 및 변경 진행")
    void permanentDelete_Success() {
        // given
        Long businessId = 10L;
        Long historyId = 100L;
        Long folderId = 50L;
        Long userId = 1L;
        NodePermanentDeleteCommand command = new NodePermanentDeleteCommand(businessId, List.of(historyId));

        User user = new User();
        ReflectionTestUtils.setField(user, "id", userId);
        given(userExistenceUseCase.findById(userId)).willReturn(Optional.of(user));

        NodeDeleteHistory mockHistory = NodeDeleteHistory.create(businessId, "1", AppClock.nowDateTime());
        ReflectionTestUtils.setField(mockHistory, "id", historyId);
        // default isRollback = false

        given(nodeDeleteHistoryPort.findHistoriesByIds(List.of(historyId)))
                .willReturn(List.of(mockHistory));

        NodeDeleteHistoryDetail mockDetail = NodeDeleteHistoryDetail.create(historyId,
                NodeDeleteTableCode.FOLDER.code(), folderId, "1", AppClock.nowDateTime());
        given(nodeDeleteHistoryPort.findDetailsByHistoryId(historyId))
                .willReturn(List.of(mockDetail));

        // 하위 모듈 없음
        given(nodeDeleteQueryPort.findModuleIdsByFolderId(folderId)).willReturn(List.of());

        NodeFolder mockFolder = new NodeFolder();
        ReflectionTestUtils.setField(mockFolder, "id", folderId);
        ReflectionTestUtils.setField(mockFolder, "nodeBusinessId", businessId);
        ReflectionTestUtils.setField(mockFolder, "name", "Test Folder");
        ReflectionTestUtils.setField(mockFolder, "isActive", false);

        given(nodeDeleteQueryPort.findFolderById(folderId)).willReturn(Optional.of(mockFolder));

        // when
        nodePermanentDeleteService.permanentDelete(command);

        // then
        // 폴더 이름과 상태가 변경되었는지 확인
        // 이름에 __DELETED__ 가 포함되어야 함
        assert(mockFolder.getName().contains("__DELETED__"));
        verify(nodeDeleteHistoryPort).deleteHistoriesAndDetails(List.of(historyId));
    }

    @Test
    @DisplayName("영구삭제 실패: 하위에 미복구된 노드가 존재하는 경우 실패")
    void permanentDelete_Fail_WhenUnrestoredChildExists() {
        // given
        Long businessId = 10L;
        Long historyId = 100L;
        Long folderId = 50L;
        Long userId = 1L;
        Long childModuleId = 60L;
        NodePermanentDeleteCommand command = new NodePermanentDeleteCommand(businessId, List.of(historyId));

        User user = new User();
        ReflectionTestUtils.setField(user, "id", userId);
        given(userExistenceUseCase.findById(userId)).willReturn(Optional.of(user));

        NodeDeleteHistory mockHistory = NodeDeleteHistory.create(businessId, "1", AppClock.nowDateTime());
        ReflectionTestUtils.setField(mockHistory, "id", historyId);
        
        given(nodeDeleteHistoryPort.findHistoriesByIds(List.of(historyId)))
                .willReturn(List.of(mockHistory));

        NodeDeleteHistoryDetail mockDetail = NodeDeleteHistoryDetail.create(historyId,
                NodeDeleteTableCode.FOLDER.code(), folderId, "1", AppClock.nowDateTime());
        given(nodeDeleteHistoryPort.findDetailsByHistoryId(historyId))
                .willReturn(List.of(mockDetail));

        // 하위 모듈이 있다고 가정
        given(nodeDeleteQueryPort.findModuleIdsByFolderId(folderId)).willReturn(List.of(childModuleId));
        // 모듈 하위 워크스트림 등은 없다고 가정
        given(nodeDeleteQueryPort.findWorkstreamIdsByModuleIds(anyList())).willReturn(List.of());

        // 해당 하위 모듈이 미복구 삭제 이력에 존재한다고 반환하도록 지정
        given(nodeDeleteHistoryPort.existsUnrestoredChildHistoryDetails(
                List.of(NodeDeleteTableCode.MODULE.code()), List.of(childModuleId)))
                .willReturn(true);

        // when & then
        assertThatThrownBy(() -> nodePermanentDeleteService.permanentDelete(command))
                .isInstanceOf(CustomApiException.class)
                .hasMessageContaining(BaseErrorCode.NODE_PERMANENT_DELETE_HAS_UNRESOLVED_CHILD_HISTORY.getValue());

        verify(nodeDeleteHistoryPort, never()).deleteHistoriesAndDetails(any());
    }
}
