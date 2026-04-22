package com.lge.winx.account.access.application;

import com.lge.winx.account.access.application.dto.BusinessUserSimpleDto;
import com.lge.winx.account.access.application.dto.BusinessUserSimpleQueryRow;
import com.lge.winx.account.access.application.dto.UserAuthorityListItemDto;
import com.lge.winx.account.access.application.dto.UserAuthorityListQuery;
import com.lge.winx.account.access.application.port.SystemUserAuthorityQueryUseCase;
import com.lge.winx.account.access.persistence.port.UserAuthorityListQueryPort;
import com.lge.winx.biz.syslog.application.port.UserInformationExcelSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.common.persistence.entity.Position;
import com.lge.winx.common.persistence.port.PositionQueryPort;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class SystemUserAuthorityQueryService implements SystemUserAuthorityQueryUseCase {

    private final UserAuthorityListQueryPort userAuthorityListQueryPort;
    private final UserInformationExcelSystemLogUseCase userInformationExcelSystemLogUseCase;
    private final PositionQueryPort positionQueryPort;

    @Override
    @PreAuthorize("@authzService.isSystemAdmin()")
    public Page<UserAuthorityListItemDto> getAdminUserAuthorities(UserAuthorityListQuery query, Pageable pageable) {
        Page<UserAuthorityListItemDto> result = userAuthorityListQueryPort.findUserAuthorities(query, pageable);
        log.debug("===> [UserAuthorityQueryService] admin user authorities queried. businessId={}, totalElements={}",
                query.businessId(), result.getTotalElements());
        return result;
    }

    @Override
    @PreAuthorize("@authzService.isSystemAdmin()")
    public List<UserAuthorityListItemDto> getAdminUserAuthoritiesForExcel(UserAuthorityListQuery query, Pageable pageable) {
        List<UserAuthorityListItemDto> result = userAuthorityListQueryPort.findUserAuthorities(query, resolveSort(pageable));
        userInformationExcelSystemLogUseCase.save(query.businessId(), SystemLogActionTypeCode.EXCEL_DOWNLOAD);
        log.debug("===> [UserAuthorityQueryService] admin user authorities excel queried. businessId={}, size={}",
                query.businessId(), result.size());
        return result;
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'USER_INFORMATION_VIEW')")
    public Page<UserAuthorityListItemDto> getBusinessUserAuthorities(Long businessId, UserAuthorityListQuery query, Pageable pageable) {
        Page<UserAuthorityListItemDto> result = userAuthorityListQueryPort.findUserAuthorities(query, pageable);
        log.debug("===> [UserAuthorityQueryService] business user authorities queried. businessId={}, totalElements={}",
                businessId, result.getTotalElements());
        return result;
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'USER_INFORMATION_EXCEL_DOWNLOAD')")
    public List<UserAuthorityListItemDto> getBusinessUserAuthoritiesForExcel(Long businessId, UserAuthorityListQuery query, Pageable pageable) {
        List<UserAuthorityListItemDto> result = userAuthorityListQueryPort.findUserAuthorities(query, resolveSort(pageable));
        userInformationExcelSystemLogUseCase.save(businessId, SystemLogActionTypeCode.EXCEL_DOWNLOAD);
        log.debug("===> [UserAuthorityQueryService] business user authorities excel queried. businessId={}, size={}",
                businessId, result.size());
        return result;
    }

    /**
     * 사업별 간단 사용자 목록. 사용자 조회 1회 + 직위 마스터 배치 조회 1회(코드 IN)로 직위명을 붙인다.
     */
    @Override
    // @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'USER_INFORMATION_VIEW')")
    public List<BusinessUserSimpleDto> findAllUsersByBusinessId(Long businessId, String lang) {
        // 1) 사용자 목록: position 테이블 조인 없이 user.position_code 만 조회 (DB 1회).
        List<BusinessUserSimpleQueryRow> rows =
                userAuthorityListQueryPort.findBusinessUserSimpleRowsByBusinessId(businessId);
        // 2) 응답에 필요한 직위 코드만 중복 제거해 모은다.
        Set<String> codes = new HashSet<>();
        for (BusinessUserSimpleQueryRow row : rows) {
            if (StringUtils.hasText(row.positionCode())) {
                codes.add(row.positionCode().trim());
            }
        }
        Map<String, String> positionNameByCode = new HashMap<>();
        if (!codes.isEmpty()) {
            // findActiveByCodes 는 code IN (...) 단일 쿼리로 일괄 조회한다. 아래 for 는 그 결과 리스트를 메모리에서 맵으로
            // 옮기는 것뿐이며, 루프마다 DB를 호출하지 않는다.
            List<Position> positions = positionQueryPort.findActiveByCodes(codes);
            for (Position p : positions) {
                positionNameByCode.put(p.getCode(), resolvePositionDisplayName(p, lang));
            }
        }
        List<BusinessUserSimpleDto> result = rows.stream()
                .map(row -> new BusinessUserSimpleDto(
                        row.id(),
                        row.name(),
                        StringUtils.hasText(row.positionCode())
                                ? positionNameByCode.get(row.positionCode().trim())
                                : null))
                .toList();
        log.debug("===> [UserAuthorityQueryService] business users queried. businessId={}, lang={}, size={}",
                businessId, lang, result.size());
        return result;
    }

    /** lang 이 영문 계열이면 name_en, 없으면 국문 name (ComCode 와 동일한 기준). */
    private static String resolvePositionDisplayName(Position position, String lang) {
        if (lang != null && lang.toLowerCase().startsWith("en")
                && StringUtils.hasText(position.getNameEn())) {
            return position.getNameEn();
        }
        return position.getName();
    }

    private Sort resolveSort(Pageable pageable) {
        if (pageable == null || pageable.getSort().isUnsorted()) {
            return Sort.by(Sort.Direction.DESC, "regDtm");
        }
        return pageable.getSort();
    }
}
