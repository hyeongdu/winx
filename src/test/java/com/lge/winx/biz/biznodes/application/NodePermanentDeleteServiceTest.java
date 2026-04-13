package com.lge.winx.biz.biznodes.application;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodePermanentDeleteCommand;
import com.lge.winx.biz.biznodes.domain.NodeDeleteTableCode;
import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistory;
import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistoryDetail;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeDeleteHistoryPort;
import com.lge.winx.biz.biznodes.persistence.port.NodePermanentDeleteCommandPort;
import com.lge.winx.biz.biznodes.persistence.port.NodePermanentDeleteQueryPort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureDeleteUseCase;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class NodePermanentDeleteServiceTest {

    private static final Long BUSINESS_ID = 10L;
    private static final Long USER_ID = 1L;

    @InjectMocks
    private NodePermanentDeleteService nodePermanentDeleteService;

    @Mock
    private NodeDeleteHistoryPort nodeDeleteHistoryPort;

    @Mock
    private NodePermanentDeleteQueryPort nodePermanentDeleteQueryPort;
    @Mock
    private NodePermanentDeleteCommandPort nodePermanentDeleteCommandPort;

    @Mock
    private MeasureDeleteUseCase measureDeleteUseCase;

    @Mock
    private UserExistenceUseCase userExistenceUseCase;

    private MockedStatic<com.lge.winx.shared.contextinfo.ContextInfoUtil> contextInfoUtilMock;

    @BeforeEach
    void setUp() {
        contextInfoUtilMock = Mockito.mockStatic(com.lge.winx.shared.contextinfo.ContextInfoUtil.class);
        contextInfoUtilMock.when(com.lge.winx.shared.contextinfo.ContextInfoUtil::getContextMemberNoToLong)
                .thenReturn(USER_ID);
    }

    @AfterEach
    void tearDown() {
        if (contextInfoUtilMock != null) {
            contextInfoUtilMock.close();
        }
    }

    @Test
    @DisplayName("영구 삭제 성공: 직접 하위의 미복구 삭제 이력이 없으면 삭제된다")
    void permanentDelete_success_whenNoDirectChildHistoryExists() {
        Long historyId = 100L;
        Long folderId = 50L;
        NodePermanentDeleteCommand command = new NodePermanentDeleteCommand(BUSINESS_ID, List.of(historyId));

        givenValidUser();
        givenHistories(history(historyId));
        given(nodeDeleteHistoryPort.findDetailsByHistoryId(historyId)).willReturn(List.of(folderDetail(historyId, folderId)));

        NodeFolder folder = new NodeFolder();
        ReflectionTestUtils.setField(folder, "id", folderId);
        ReflectionTestUtils.setField(folder, "nodeBusinessId", BUSINESS_ID);
        ReflectionTestUtils.setField(folder, "name", "Test Folder");
        ReflectionTestUtils.setField(folder, "isActive", false);
        given(nodePermanentDeleteQueryPort.findFolderById(folderId)).willReturn(Optional.of(folder));

        nodePermanentDeleteService.permanentDelete(command);

        verify(nodePermanentDeleteCommandPort).deleteHistoriesAndDetails(List.of(historyId));
    }

    @Test
    @DisplayName("영구 삭제 실패: folder 하위 module 미복구 삭제 이력이 있으면 삭제할 수 없다")
    void permanentDelete_fail_whenFolderHasUnrestoredModuleHistory() {
        Long historyId = 110L;
        Long folderId = 51L;
        NodePermanentDeleteCommand command = new NodePermanentDeleteCommand(BUSINESS_ID, List.of(historyId));

        givenValidUser();
        givenHistories(history(historyId));
        given(nodeDeleteHistoryPort.findDetailsByHistoryId(historyId)).willReturn(List.of(folderDetail(historyId, folderId)));
        given(nodePermanentDeleteQueryPort.existsUnrestoredModuleHistoryByFolderIds(List.of(folderId), List.of()))
                .willReturn(true);

        assertThatThrownBy(() -> nodePermanentDeleteService.permanentDelete(command))
                .isInstanceOf(CustomApiException.class);

        verify(nodePermanentDeleteCommandPort, never()).deleteHistoriesAndDetails(any());
        verify(nodePermanentDeleteQueryPort, never()).findFolderById(any());
    }

    @Test
    @DisplayName("영구 삭제 실패: workstream 하위 project 미복구 삭제 이력이 있으면 삭제할 수 없다")
    void permanentDelete_fail_whenWorkstreamHasUnrestoredProjectHistory() {
        Long historyId = 200L;
        Long workstreamId = 70L;
        NodePermanentDeleteCommand command = new NodePermanentDeleteCommand(BUSINESS_ID, List.of(historyId));

        givenValidUser();
        givenHistories(history(historyId));
        given(nodeDeleteHistoryPort.findDetailsByHistoryId(historyId))
                .willReturn(List.of(workstreamDetail(historyId, workstreamId)));
        given(nodePermanentDeleteQueryPort.existsUnrestoredProjectHistoryByWorkstreamIds(List.of(workstreamId), List.of()))
                .willReturn(true);

        assertThatThrownBy(() -> nodePermanentDeleteService.permanentDelete(command))
                .isInstanceOf(CustomApiException.class);

        verify(nodePermanentDeleteCommandPort, never()).deleteHistoriesAndDetails(any());
        verify(nodePermanentDeleteQueryPort, never()).findWorkstreamById(any());
    }

    @Test
    @DisplayName("영구 삭제 실패: workstream 직속 initiative 미복구 삭제 이력이 있으면 삭제할 수 없다")
    void permanentDelete_fail_whenWorkstreamHasUnrestoredDirectInitiativeHistory() {
        Long historyId = 210L;
        Long workstreamId = 71L;
        NodePermanentDeleteCommand command = new NodePermanentDeleteCommand(BUSINESS_ID, List.of(historyId));

        givenValidUser();
        givenHistories(history(historyId));
        given(nodeDeleteHistoryPort.findDetailsByHistoryId(historyId))
                .willReturn(List.of(workstreamDetail(historyId, workstreamId)));
        given(nodePermanentDeleteQueryPort.existsUnrestoredProjectHistoryByWorkstreamIds(List.of(workstreamId), List.of()))
                .willReturn(false);
        given(nodePermanentDeleteQueryPort.existsUnrestoredInitiativeHistoryByWorkstreamIds(List.of(workstreamId), List.of()))
                .willReturn(true);

        assertThatThrownBy(() -> nodePermanentDeleteService.permanentDelete(command))
                .isInstanceOf(CustomApiException.class);

        verify(nodePermanentDeleteCommandPort, never()).deleteHistoriesAndDetails(any());
        verify(nodePermanentDeleteQueryPort, never()).findWorkstreamById(any());
    }

    @Test
    @DisplayName("영구 삭제 성공: 함께 선택한 하위 project 이력은 blocker로 보지 않는다")
    void permanentDelete_success_whenWorkstreamAndProjectAreDeletedTogether() {
        Long workstreamHistoryId = 300L;
        Long projectHistoryId = 301L;
        Long workstreamId = 80L;
        Long projectId = 81L;
        NodePermanentDeleteCommand command =
                new NodePermanentDeleteCommand(BUSINESS_ID, List.of(workstreamHistoryId, projectHistoryId));

        givenValidUser();
        givenHistories(history(workstreamHistoryId), history(projectHistoryId));
        given(nodeDeleteHistoryPort.findDetailsByHistoryId(workstreamHistoryId))
                .willReturn(List.of(workstreamDetail(workstreamHistoryId, workstreamId)));
        given(nodeDeleteHistoryPort.findDetailsByHistoryId(projectHistoryId))
                .willReturn(List.of(projectDetail(projectHistoryId, projectId)));

        NodeWorkstream workstream = Mockito.mock(NodeWorkstream.class);
        given(workstream.getNodeBusinessId()).willReturn(BUSINESS_ID);
        given(workstream.getName()).willReturn("WS");
        given(nodePermanentDeleteQueryPort.findWorkstreamById(workstreamId)).willReturn(Optional.of(workstream));

        NodeProject project = Mockito.mock(NodeProject.class);
        given(project.getNodeBusinessId()).willReturn(BUSINESS_ID);
        given(project.getName()).willReturn("PRJ");
        given(nodePermanentDeleteQueryPort.findProjectById(projectId)).willReturn(Optional.of(project));

        nodePermanentDeleteService.permanentDelete(command);

        verify(nodePermanentDeleteQueryPort)
                .existsUnrestoredProjectHistoryByWorkstreamIds(List.of(workstreamId), List.of(projectId));
        verify(nodePermanentDeleteCommandPort).deleteHistoriesAndDetails(List.of(workstreamHistoryId, projectHistoryId));
    }

    @Test
    @DisplayName("영구 삭제 성공: 함께 선택한 workstream 직속 initiative 이력은 blocker로 보지 않는다")
    void permanentDelete_success_whenWorkstreamAndDirectInitiativeAreDeletedTogether() {
        Long workstreamHistoryId = 400L;
        Long initiativeHistoryId = 401L;
        Long workstreamId = 90L;
        Long initiativeId = 91L;
        NodePermanentDeleteCommand command =
                new NodePermanentDeleteCommand(BUSINESS_ID, List.of(workstreamHistoryId, initiativeHistoryId));

        givenValidUser();
        givenHistories(history(workstreamHistoryId), history(initiativeHistoryId));
        given(nodeDeleteHistoryPort.findDetailsByHistoryId(workstreamHistoryId))
                .willReturn(List.of(workstreamDetail(workstreamHistoryId, workstreamId)));
        given(nodeDeleteHistoryPort.findDetailsByHistoryId(initiativeHistoryId))
                .willReturn(List.of(initiativeDetail(initiativeHistoryId, initiativeId)));
        given(nodePermanentDeleteQueryPort.existsUnrestoredProjectHistoryByWorkstreamIds(List.of(workstreamId), List.of()))
                .willReturn(false);

        NodeWorkstream workstream = Mockito.mock(NodeWorkstream.class);
        given(workstream.getNodeBusinessId()).willReturn(BUSINESS_ID);
        given(workstream.getName()).willReturn("WS");
        given(nodePermanentDeleteQueryPort.findWorkstreamById(workstreamId)).willReturn(Optional.of(workstream));

        NodeInitiative initiative = Mockito.mock(NodeInitiative.class);
        given(initiative.getNodeBusinessId()).willReturn(BUSINESS_ID);
        given(initiative.getName()).willReturn("INIT");
        given(nodePermanentDeleteQueryPort.findInitiativeById(initiativeId)).willReturn(Optional.of(initiative));

        nodePermanentDeleteService.permanentDelete(command);

        verify(nodePermanentDeleteQueryPort)
                .existsUnrestoredInitiativeHistoryByWorkstreamIds(List.of(workstreamId), List.of(initiativeId));
        verify(nodePermanentDeleteCommandPort).deleteHistoriesAndDetails(List.of(workstreamHistoryId, initiativeHistoryId));
    }

    private void givenValidUser() {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", USER_ID);
        given(userExistenceUseCase.findById(USER_ID)).willReturn(Optional.of(user));
    }

    private void givenHistories(NodeDeleteHistory... histories) {
        given(nodeDeleteHistoryPort.findHistoriesByIds(any())).willAnswer(invocation -> {
            List<Long> historyIds = invocation.getArgument(0);
            return List.of(histories).stream()
                    .filter(history -> historyIds.contains(history.getId()))
                    .toList();
        });
    }

    private NodeDeleteHistory history(Long historyId) {
        NodeDeleteHistory history = NodeDeleteHistory.create(BUSINESS_ID, String.valueOf(USER_ID), AppClock.nowDateTime());
        ReflectionTestUtils.setField(history, "id", historyId);
        return history;
    }

    private NodeDeleteHistoryDetail folderDetail(Long historyId, Long folderId) {
        return NodeDeleteHistoryDetail.create(
                historyId, NodeDeleteTableCode.FOLDER.code(), folderId, String.valueOf(USER_ID), AppClock.nowDateTime());
    }

    private NodeDeleteHistoryDetail workstreamDetail(Long historyId, Long workstreamId) {
        return NodeDeleteHistoryDetail.create(historyId, NodeDeleteTableCode.WORKSTREAM.code(), workstreamId,
                String.valueOf(USER_ID), AppClock.nowDateTime());
    }

    private NodeDeleteHistoryDetail projectDetail(Long historyId, Long projectId) {
        return NodeDeleteHistoryDetail.create(historyId, NodeDeleteTableCode.PROJECT.code(), projectId,
                String.valueOf(USER_ID), AppClock.nowDateTime());
    }

    private NodeDeleteHistoryDetail initiativeDetail(Long historyId, Long initiativeId) {
        return NodeDeleteHistoryDetail.create(historyId, NodeDeleteTableCode.INITIATIVE.code(), initiativeId,
                String.valueOf(USER_ID), AppClock.nowDateTime());
    }
}
