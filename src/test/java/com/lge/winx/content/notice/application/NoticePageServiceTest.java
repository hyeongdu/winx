package com.lge.winx.content.notice.application;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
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
    private ComCodeQueryUseCase comCodeQueryUseCase;

    @InjectMocks
    private NoticePageService noticePageService;

    private MockedStatic<ContextInfoUtil> contextInfoUtilMockedStatic;
    private MockedStatic<AppClock> appClockMockedStatic;

    private static final Long MOCK_USER_ID = 123L;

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
        Notice notice = createNotice(1L);
        Page<Notice> noticePage = new PageImpl<>(List.of(notice));
        when(noticeQueryPort.findAll(any(Long.class), any(Pageable.class))).thenReturn(noticePage);
        when(noticeRolePermissionQueryPort.findByNoticeIds(anyList())).thenReturn(List.of());
        when(roleQueryPort.findRoleNamesByCodes(any())).thenReturn(Map.of());

        Page<NoticeSummaryDto> result = noticePageService.getNoticesLegacy(0, 10, "regDtm,desc", 1L, "en", null);

        assertThat(result).isNotNull();
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    void getNoticesLegacy_emptyResult() {
        when(noticeQueryPort.findAll(any(Long.class), any(Pageable.class))).thenReturn(Page.empty());

        Page<NoticeSummaryDto> result = noticePageService.getNoticesLegacy(0, 10, "regDtm,desc", 1L, "en", null);

        assertThat(result).isNotNull();
        assertThat(result.getTotalElements()).isZero();
    }

    // ======================== getNoticesQuerydsl ========================

    @Test
    void getNoticesQuerydsl_success() {
        Notice notice = createNotice(1L);
        Page<Notice> noticePage = new PageImpl<>(List.of(notice));
        when(noticeQueryPort.findAll(any(NoticeSearchCondition.class), any(Pageable.class))).thenReturn(noticePage);
        when(noticeRolePermissionQueryPort.findByNoticeIds(anyList())).thenReturn(List.of());
        when(roleQueryPort.findRoleNamesByCodes(any())).thenReturn(Map.of());

        Page<NoticeSummaryDto> result = noticePageService.getNoticesQuerydsl(0, 10, "regDtm,desc", "테스트", true, "en");

        assertThat(result).isNotNull();
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    void getNoticesQuerydsl_withRolePermissions() {
        Notice notice = createNotice(1L);
        Page<Notice> noticePage = new PageImpl<>(List.of(notice));
        NoticeRolePermission permission = createPermission(notice, "ROLE_ADMIN");

        when(noticeQueryPort.findAll(any(NoticeSearchCondition.class), any(Pageable.class))).thenReturn(noticePage);
        when(noticeRolePermissionQueryPort.findByNoticeIds(anyList())).thenReturn(List.of(permission));
        when(roleQueryPort.findRoleNamesByCodes(any())).thenReturn(Map.of("ROLE_ADMIN", "관리자"));

        Page<NoticeSummaryDto> result = noticePageService.getNoticesQuerydsl(0, 10, "regDtm,desc", null, null, "en");

        assertThat(result.getContent().get(0).getRoles()).contains("관리자");
    }

    // ======================== getTop3Notices ========================

    @Test
    void getTop3Notices_success() {
        when(userBusinessRoleQueryUseCase.findRoleCode(MOCK_USER_ID, 1L)).thenReturn(Optional.of("00"));
        when(noticeQueryPort.findTop3ByBusinessId(1L, "00", false))
                .thenReturn(List.of(createNotice(1L), createNotice(2L), createNotice(3L)));

        List<NoticeTopSummaryDto> result = noticePageService.getTop3Notices(1L, "en");

        assertThat(result).hasSize(3);
    }

    @Test
    void getTop3Notices_emptyResult() {
        when(userBusinessRoleQueryUseCase.findRoleCode(MOCK_USER_ID, 1L)).thenReturn(Optional.of("00"));
        when(noticeQueryPort.findTop3ByBusinessId(1L, "00", false)).thenReturn(Collections.emptyList());

        List<NoticeTopSummaryDto> result = noticePageService.getTop3Notices(1L, "en");

        assertThat(result).isEmpty();
    }

    // ======================== helpers ========================

    private Notice createNotice(Long id) {
        Notice notice = new Notice();
        notice.setId(id);
        notice.setNodeBusinessId(1L);
        notice.setTitle("공지 " + id);
        notice.setContent("내용 " + id);
        notice.setStartDate(LocalDate.now());
        notice.setEndDate(LocalDate.now().plusDays(7));
        notice.setIsActive(true);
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
