package com.lge.winx.account.access.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.dto.BusinessUserSimpleDto;
import com.lge.winx.account.access.application.dto.BusinessUserSimpleQueryRow;
import com.lge.winx.account.access.application.dto.UserAuthorityListItemDto;
import com.lge.winx.account.access.application.dto.UserAuthorityListQuery;
import com.lge.winx.account.access.persistence.port.UserAuthorityListQueryPort;
import com.lge.winx.biz.syslog.application.port.UserInformationExcelSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.common.persistence.entity.Position;
import com.lge.winx.common.persistence.port.PositionQueryPort;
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
class SystemUserAuthorityQueryServiceTest {

    @Mock
    private UserAuthorityListQueryPort userAuthorityListQueryPort;

    @Mock
    private UserInformationExcelSystemLogUseCase userInformationExcelSystemLogUseCase;

    @Mock
    private PositionQueryPort positionQueryPort;

    @InjectMocks
    private SystemUserAuthorityQueryService userAuthorityQueryService;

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
    @DisplayName("사업별 사용자 간단 목록 조회 시 id·name·직위명을 응답한다")
    void findAllUsersByBusinessId_returnsSimpleUsers() {
        // Given
        List<BusinessUserSimpleQueryRow> rows = List.of(
                new BusinessUserSimpleQueryRow(1L, "Kim", "P01"),
                new BusinessUserSimpleQueryRow(2L, "Lee", "P02"));
        when(userAuthorityListQueryPort.findBusinessUserSimpleRowsByBusinessId(10L)).thenReturn(rows);

        Position p1 = new Position();
        p1.setCode("P01");
        p1.setName("책임");
        p1.setNameEn("Manager");
        Position p2 = new Position();
        p2.setCode("P02");
        p2.setName("선임");
        p2.setNameEn("Senior");
        when(positionQueryPort.findActiveByCodes(any())).thenReturn(List.of(p1, p2));

        // When
        List<BusinessUserSimpleDto> result = userAuthorityQueryService.findAllUsersByBusinessId(10L, "ko");

        // Then
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo(1L);
        assertThat(result.get(0).getName()).isEqualTo("Kim");
        assertThat(result.get(0).getPositionName()).isEqualTo("책임");
        assertThat(result.get(1).getPositionName()).isEqualTo("선임");
        verify(userAuthorityListQueryPort).findBusinessUserSimpleRowsByBusinessId(10L);
        verify(positionQueryPort).findActiveByCodes(any());
    }

    private UserAuthorityListItemDto createItem(Long userId, Long businessId, String userName) {
        return new UserAuthorityListItemDto(
                userId,
                userName,
                userName.toLowerCase() + "@lge.com",
                userName.toLowerCase() + ".sub@lge.com",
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
