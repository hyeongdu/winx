package com.lge.winx.account.access.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.dto.BusinessUserSimpleDto;
import com.lge.winx.account.access.application.dto.UserAuthorityListItemDto;
import com.lge.winx.account.access.application.dto.UserAuthorityListQuery;
import com.lge.winx.account.access.persistence.port.UserAuthorityListQueryPort;
import com.lge.winx.biz.syslog.application.port.UserInformationExcelSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class UserAuthorityQueryServiceTest {

    @Mock
    private UserAuthorityListQueryPort userAuthorityListQueryPort;

    @Mock
    private UserInformationExcelSystemLogUseCase userInformationExcelSystemLogUseCase;

    @InjectMocks
    private UserAuthorityQueryService userAuthorityQueryService;

    @Test
    @DisplayName("Admin User Information 목록 조회 시 페이지 결과를 응답한다")
    void getAdminUserAuthorities_returnsPagedUserAuthorities() {
        // Given
        UserAuthorityListQuery query = new UserAuthorityListQuery(1L, "Kim", null, null, null, null);
        Pageable pageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "regDtm"));
        Page<UserAuthorityListItemDto> page = new PageImpl<>(List.of(createItem(1L, 1L, "Kim")));
        when(userAuthorityListQueryPort.findUserAuthorities(query, pageable)).thenReturn(page);

        // When
        Page<UserAuthorityListItemDto> result = userAuthorityQueryService.getAdminUserAuthorities(query, pageable);

        // Then
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getUserName()).isEqualTo("Kim");
        verify(userAuthorityListQueryPort).findUserAuthorities(query, pageable);
    }

    @Test
    @DisplayName("Admin User Information 엑셀 조회 시 기본 정렬을 적용하고 다운로드 로그를 남긴다")
    void getAdminUserAuthoritiesForExcel_appliesDefaultSortAndWritesExcelLog() {
        // Given
        UserAuthorityListQuery query = new UserAuthorityListQuery(null, null, null, null, null, null);
        Pageable pageable = PageRequest.of(0, 20, Sort.unsorted());
        List<UserAuthorityListItemDto> items = List.of(createItem(1L, 1L, "Kim"));
        when(userAuthorityListQueryPort.findUserAuthorities(query, Sort.by(Sort.Direction.DESC, "regDtm")))
                .thenReturn(items);

        // When
        List<UserAuthorityListItemDto> result = userAuthorityQueryService.getAdminUserAuthoritiesForExcel(query, pageable);

        // Then
        assertThat(result).hasSize(1);
        verify(userAuthorityListQueryPort).findUserAuthorities(query, Sort.by(Sort.Direction.DESC, "regDtm"));
        verify(userInformationExcelSystemLogUseCase).save(null, SystemLogActionTypeCode.EXCEL_DOWNLOAD);
    }

    @Test
    @DisplayName("사업별 User Information 목록 조회 시 business 조건 페이지 결과를 응답한다")
    void getBusinessUserAuthorities_returnsPagedUserAuthoritiesByBusiness() {
        // Given
        UserAuthorityListQuery query = new UserAuthorityListQuery(10L, null, null, null, null, "05");
        Pageable pageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "userName"));
        Page<UserAuthorityListItemDto> page = new PageImpl<>(List.of(createItem(2L, 10L, "Lee")));
        when(userAuthorityListQueryPort.findUserAuthorities(query, pageable)).thenReturn(page);

        // When
        Page<UserAuthorityListItemDto> result = userAuthorityQueryService.getBusinessUserAuthorities(10L, query, pageable);

        // Then
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getBusinessId()).isEqualTo(10L);
        verify(userAuthorityListQueryPort).findUserAuthorities(query, pageable);
    }

    @Test
    @DisplayName("사업별 User Information 엑셀 조회 시 요청 정렬을 적용하고 다운로드 로그를 남긴다")
    void getBusinessUserAuthoritiesForExcel_appliesRequestedSortAndWritesExcelLog() {
        // Given
        UserAuthorityListQuery query = new UserAuthorityListQuery(10L, null, null, null, null, null);
        Pageable pageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "userName"));
        List<UserAuthorityListItemDto> items = List.of(createItem(3L, 10L, "Park"));
        when(userAuthorityListQueryPort.findUserAuthorities(query, Sort.by(Sort.Direction.ASC, "userName")))
                .thenReturn(items);

        // When
        List<UserAuthorityListItemDto> result =
                userAuthorityQueryService.getBusinessUserAuthoritiesForExcel(10L, query, pageable);

        // Then
        assertThat(result).hasSize(1);
        verify(userAuthorityListQueryPort).findUserAuthorities(query, Sort.by(Sort.Direction.ASC, "userName"));
        verify(userInformationExcelSystemLogUseCase).save(10L, SystemLogActionTypeCode.EXCEL_DOWNLOAD);
    }

    @Test
    @DisplayName("사업별 사용자 간단 목록 조회 시 활성 사용자 id와 name 목록을 응답한다")
    void findAllUsersByBusinessId_returnsSimpleUsers() {
        // Given
        List<BusinessUserSimpleDto> items = List.of(
                new BusinessUserSimpleDto(1L, "Kim"),
                new BusinessUserSimpleDto(2L, "Lee"));
        when(userAuthorityListQueryPort.findAllUsersByBusinessId(10L)).thenReturn(items);

        // When
        List<BusinessUserSimpleDto> result = userAuthorityQueryService.findAllUsersByBusinessId(10L);

        // Then
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo(1L);
        assertThat(result.get(0).getName()).isEqualTo("Kim");
        verify(userAuthorityListQueryPort).findAllUsersByBusinessId(10L);
    }

    private UserAuthorityListItemDto createItem(Long userId, Long businessId, String userName) {
        return new UserAuthorityListItemDto(
                userId,
                userName,
                userName.toLowerCase() + "@lge.com",
                "LGE",
                "HQ",
                "Manager",
                businessId,
                "Business " + businessId,
                "05",
                "PMO",
                "remarks",
                LocalDateTime.now());
    }
}
