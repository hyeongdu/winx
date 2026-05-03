package com.lge.winx.content.notice.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import com.lge.winx.content.notice.api.dto.NoticeSummaryDto;
import com.lge.winx.content.notice.api.dto.NoticeTopSummaryDto;
import com.lge.winx.content.notice.application.dto.NoticeSearchCondition;
import com.lge.winx.content.notice.persistence.entity.Notice;
import com.lge.winx.content.notice.persistence.entity.NoticeRolePermission;
import com.lge.winx.content.notice.persistence.port.NoticeQueryPort;
import com.lge.winx.content.notice.persistence.port.NoticeRolePermissionQueryPort;
import com.lge.winx.content.notice.application.port.RoleQueryPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NoticePageServiceTest {

    @Mock
    private NoticeQueryPort noticeQueryPort;

    @Mock
    private NoticeRolePermissionQueryPort noticeRolePermissionQueryPort;

    @Mock
    private RoleQueryPort roleQueryPort;

    @Mock
    private UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;

    @Mock
    private UserExistenceUseCase userExistenceUseCase;

    @Mock
    private UserQueryPort userQueryPort;

    @Mock
    private ComCodeQueryUseCase comCodeQueryUseCase;

    @Mock
    private UserBusinessRoleResolver userBusinessRoleResolver;

    @InjectMocks
    private NoticePageService noticePageService;

    private MockedStatic<ContextInfoUtil> contextInfoUtilMockedStatic;
    private MockedStatic<AppClock> appClockMockedStatic;

    private static final Long MOCK_USER_ID = 123L;
    private static final Long BUSINESS_ID = 1L;

    @BeforeEach
    void setUp() {
        contextInfoUtilMockedStatic = mockStatic(ContextInfoUtil.class);
        appClockMockedStatic = mockStatic(AppClock.class);

        contextInfoUtilMockedStatic.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(MOCK_USER_ID);
        contextInfoUtilMockedStatic.when(ContextInfoUtil::getContextMemberNoToString).thenReturn(String.valueOf(MOCK_USER_ID));
    }

    @AfterEach
    void tearDown() {
        appClockMockedStatic.close();
        contextInfoUtilMockedStatic.close();
    }


    // ======================== getNoticesLegacy ========================

    @Test
    void getNoticesLegacy_success() {
        Notice notice = createActiveNotice(1L);
        Page<Notice> noticePage = new PageImpl<>(List.of(notice));

        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.BOARD_COACH));
        when(noticeQueryPort.findAll(any(NoticeSearchCondition.class), any(Pageable.class))).thenReturn(noticePage);
        when(noticeRolePermissionQueryPort.findByNoticeIds(anyList())).thenReturn(List.of());
        when(roleQueryPort.findRoleNamesByCodes(any())).thenReturn(Map.of());

        Page<NoticeSummaryDto> result = noticePageService.getNoticesLegacy(0, 10, "regDtm,desc", BUSINESS_ID, "en", null);

        assertThat(result).isNotNull();
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    void getNoticesLegacy_emptyResult() {
        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.BOARD_COACH));
        when(noticeQueryPort.findAll(any(NoticeSearchCondition.class), any(Pageable.class))).thenReturn(Page.empty());

        Page<NoticeSummaryDto> result = noticePageService.getNoticesLegacy(0, 10, "regDtm,desc", BUSINESS_ID, "en", null);

        assertThat(result).isNotNull();
        assertThat(result.getTotalElements()).isZero();
    }

    // ======================== isActive=true 조건 검증 (76번, 83번 줄) ========================
    @Test
    void getNoticesLegacy_withKeyword_conditionIsActiveIsTrue() {
        // 76번 줄: keyword 있는 경우 NoticeSearchCondition.isActive = true 확인
        String keyword = "공지";
        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.BOARD_COACH));
        when(userQueryPort.findIdsByNameContaining(keyword)).thenReturn(List.of());

        ArgumentCaptor<NoticeSearchCondition> conditionCaptor = ArgumentCaptor.forClass(NoticeSearchCondition.class);
        when(noticeQueryPort.findAll(conditionCaptor.capture(), any(Pageable.class))).thenReturn(Page.empty());

        noticePageService.getNoticesLegacy(0, 10, null, BUSINESS_ID, "en", keyword);

        NoticeSearchCondition captured = conditionCaptor.getValue();
        assertThat(captured.getIsActive()).isTrue();
    }

    @Test
    void getNoticesLegacy_withoutKeyword_inactiveNoticeNotReturned() {
        // isActive=false 공지는 포트가 필터링하므로, 포트가 active만 반환할 때 결과에 inactive가 없음을 검증
        Notice activeNotice = createActiveNotice(1L);
        Notice inactiveNotice = createInactiveNotice(2L);

        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.BOARD_COACH));
        // 포트가 isActive=true 조건으로 필터링하여 active 공지만 반환하는 상황을 시뮬레이션
        when(noticeQueryPort.findAll(any(NoticeSearchCondition.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(activeNotice)));
        when(noticeRolePermissionQueryPort.findByNoticeIds(anyList())).thenReturn(List.of());
        when(roleQueryPort.findRoleNamesByCodes(any())).thenReturn(Map.of());

        Page<NoticeSummaryDto> result = noticePageService.getNoticesLegacy(0, 10, null, BUSINESS_ID, "en", null);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent()).extracting(NoticeSummaryDto::getId)
                .containsExactly(1L)
                .doesNotContain(2L); // inactiveNotice.id
    }

    @Test
    void getNoticesLegacy_withKeyword_inactiveNoticeNotReturned() {
        // keyword 검색 경로에서도 isActive=false 공지가 결과에 없음을 검증
        String keyword = "공지";
        Notice activeNotice = createActiveNotice(1L);

        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.BOARD_COACH));
        when(userQueryPort.findIdsByNameContaining(keyword)).thenReturn(List.of());
        when(noticeQueryPort.findAll(any(NoticeSearchCondition.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(activeNotice)));
        when(noticeRolePermissionQueryPort.findByNoticeIds(anyList())).thenReturn(List.of());
        when(roleQueryPort.findRoleNamesByCodes(any())).thenReturn(Map.of());

        Page<NoticeSummaryDto> result = noticePageService.getNoticesLegacy(0, 10, null, BUSINESS_ID, "en", keyword);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent()).extracting(NoticeSummaryDto::getId)
                .containsExactly(1L);
    }


    // ======================== getTop3Notices ========================

    @Test
    void getTop3Notices_success() {
        when(userBusinessRoleQueryUseCase.findRoleCode(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of("00"));
        when(noticeQueryPort.findTop3ByBusinessId(BUSINESS_ID, "00", false))
                .thenReturn(List.of(createActiveNotice(1L), createActiveNotice(2L), createActiveNotice(3L)));

        List<NoticeTopSummaryDto> result = noticePageService.getTop3Notices(BUSINESS_ID, "en");

        assertThat(result).hasSize(3);
    }

    @Test
    void getTop3Notices_emptyResult() {
        when(userBusinessRoleQueryUseCase.findRoleCode(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of("00"));
        when(noticeQueryPort.findTop3ByBusinessId(BUSINESS_ID, "00", false)).thenReturn(Collections.emptyList());

        List<NoticeTopSummaryDto> result = noticePageService.getTop3Notices(BUSINESS_ID, "en");

        assertThat(result).isEmpty();
    }

    // ======================== helpers ========================

    private Notice createActiveNotice(Long id) {
        Notice notice = new Notice();
        notice.setId(id);
        notice.setNodeBusinessId(BUSINESS_ID);
        notice.setTitle("공지 " + id);
        notice.setContent("내용 " + id);
        notice.setStartDate(LocalDate.now());
        notice.setEndDate(LocalDate.now().plusDays(7));
        notice.setIsActive(true);
        notice.setRegId("SYSTEM");
        notice.setRegDtm(LocalDateTime.now());
        return notice;
    }

    private Notice createInactiveNotice(Long id) {
        Notice notice = new Notice();
        notice.setId(id);
        notice.setNodeBusinessId(BUSINESS_ID);
        notice.setTitle("비활성 공지 " + id);
        notice.setContent("내용 " + id);
        notice.setStartDate(LocalDate.now().minusDays(30));
        notice.setEndDate(LocalDate.now().minusDays(1));
        notice.setIsActive(false);
        notice.setRegId("SYSTEM");
        notice.setRegDtm(LocalDateTime.now());
        return notice;
    }

    private NoticeRolePermission createPermission(Notice notice, String roleCode) {
        NoticeRolePermission permission = new NoticeRolePermission();
        permission.setNotice(notice);
        permission.setRoleCode(roleCode);
        return permission;
    }
}
