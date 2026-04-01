package com.lge.winx.content.notice.application;

import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.content.notice.api.dto.NoticeSummaryDto;
import com.lge.winx.content.notice.api.dto.NoticeTopSummaryDto;
import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.content.notice.application.dto.NoticeSearchCondition;
import com.lge.winx.content.notice.application.port.NoticePageUseCase;
import com.lge.winx.content.notice.application.port.RoleQueryPort;
import com.lge.winx.content.notice.persistence.entity.Notice;
import com.lge.winx.content.notice.persistence.entity.NoticeRolePermission;
import com.lge.winx.content.notice.persistence.port.NoticeQueryPort;
import com.lge.winx.content.notice.persistence.port.NoticeRolePermissionQueryPort;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.paging.PageSortUtil;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Collections;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NoticePageService implements NoticePageUseCase {

    private static final List<String> ALLOWED_SORT_FIELDS = List.of(
            "id", "title", "startDate", "endDate", "isActive", "regDtm");

    private final NoticeQueryPort noticeQueryPort;
    private final NoticeRolePermissionQueryPort noticeRolePermissionQueryPort;
    private final RoleQueryPort roleQueryPort;
    private final UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;
    private final UserExistenceUseCase userExistenceUseCase;

    @Override
    public Page<NoticeSummaryDto> getNoticesLegacy(int page, int size, String sort, Long businessId) {
        Pageable pageable = PageRequest.of(page, size, parseSort(sort));

        PageSortUtil.validateSort(pageable, ALLOWED_SORT_FIELDS);

        Page<Notice> notices = noticeQueryPort.findAll(businessId, pageable);
        return mapWithRoles(notices);
    }

    @Override
    public Page<NoticeSummaryDto> getNoticesQuerydsl(int page, int size, String sort, String title, Boolean isActive) {
        Pageable pageable = PageRequest.of(page, size, parseSort(sort));
        PageSortUtil.validateSort(pageable, ALLOWED_SORT_FIELDS);

        NoticeSearchCondition condition = NoticeSearchCondition.builder()
                .title(title)
                .isActive(isActive)
                .build();
        Page<Notice> notices = noticeQueryPort.findAll(condition, pageable);
        return mapWithRoles(notices);
    }

    @Override
    public List<NoticeTopSummaryDto> getTop3Notices(Long businessId) {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();
        String userRoleCode = userBusinessRoleQueryUseCase.findRoleCode(userId, businessId)
                .orElse(null);

        List<Notice> notices = noticeQueryPort.findTop3ByBusinessId(businessId, userRoleCode);

        String memberNo = ContextInfoUtil.getContextMemberNoToString();

        if (notices.isEmpty()) {
            return Collections.emptyList();
        }

        Map<String, String> regNameByRegId = resolveRegNames(notices);

        return notices.stream()
                .map(notice -> toTopSummaryDto(notice, regNameByRegId.getOrDefault(notice.getRegId(), notice.getRegId())))
                .toList();
    }

    private Page<NoticeSummaryDto> mapWithRoles(Page<Notice> notices) {
        if (notices.isEmpty()) {
            return notices.map(this::toSummaryDto);
        }

        Map<Long, List<String>> roleCodesByNoticeId = findRoleCodesByNoticeId(notices.getContent());
        Set<String> roleCodes = roleCodesByNoticeId.values().stream()
                .flatMap(List::stream)
                .collect(Collectors.toSet());

        Map<String, String> roleNamesByCode = roleQueryPort.findRoleNamesByCodes(roleCodes);
        Map<String, String> regNameByRegId = resolveRegNames(notices.getContent());

        return notices.map(notice -> toSummaryDto(
                notice,
                toRoleNames(roleCodesByNoticeId.get(notice.getId()), roleNamesByCode),
                regNameByRegId.getOrDefault(notice.getRegId(), notice.getRegId())));
    }

    private Map<String, String> resolveRegNames(List<Notice> notices) {
        List<Long> userIds = notices.stream()
                .map(Notice::getRegId)
                .filter(Objects::nonNull)
                .map(id -> {
                    try { return Long.parseLong(id); }
                    catch (NumberFormatException e) { return null; }
                })
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }

        return userExistenceUseCase.findAllById(userIds).stream()
                .collect(Collectors.toMap(
                        user -> String.valueOf(user.getId()),
                        user -> user.getName() != null && !user.getName().isBlank()
                                ? user.getName() : String.valueOf(user.getId())));
    }

    private Sort parseSort(String sort) {

        if (sort == null || sort.isBlank()) {
            return Sort.by(Sort.Direction.DESC, "regDtm");
        }

        String[] parts = sort.split(",", 2);
        String property = parts[0].trim();
        Sort.Direction direction = (parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim()))
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        return Sort.by(direction, property);
    }

    private NoticeSummaryDto toSummaryDto(Notice notice) {
        return toSummaryDto(notice, Collections.emptyList(), notice.getRegId());
    }

    private NoticeSummaryDto toSummaryDto(Notice notice, List<String> roles) {
        return toSummaryDto(notice, roles, notice.getRegId());
    }

    private NoticeSummaryDto toSummaryDto(Notice notice, List<String> roles, String regName) {
        NoticeSummaryDto dto = new NoticeSummaryDto();
        dto.setId(notice.getId());
        dto.setTitle(notice.getTitle());
        dto.setStartDate(notice.getStartDate());
        dto.setEndDate(notice.getEndDate());
        dto.setIsActive(notice.getIsActive());
        dto.setRegName(regName);
        dto.setRegDtm(notice.getRegDtm());
        dto.setRoles(roles);
        return dto;
    }

    private NoticeTopSummaryDto toTopSummaryDto(Notice notice, String regName) {
        NoticeTopSummaryDto dto = new NoticeTopSummaryDto();
        dto.setId(notice.getId());
        dto.setTitle(notice.getTitle());
        dto.setRegName(regName);
        dto.setRegDtm(notice.getRegDtm());
        return dto;
    }

    private Map<Long, List<String>> findRoleCodesByNoticeId(List<Notice> notices) {
        List<Long> noticeIds = notices.stream().map(Notice::getId).toList();
        List<NoticeRolePermission> permissions = noticeRolePermissionQueryPort.findByNoticeIds(noticeIds);
        return permissions.stream()
                .collect(Collectors.groupingBy(
                        permission -> permission.getNotice().getId(),
                        Collectors.mapping(NoticeRolePermission::getRoleCode, Collectors.toList())));
    }

    private List<String> toRoleNames(List<String> roleCodes, Map<String, String> roleNamesByCode) {
        if (roleCodes == null || roleCodes.isEmpty()) {
            return Collections.emptyList();
        }
        return roleCodes.stream()
                .map(roleNamesByCode::get)
                .filter(name -> name != null && !name.isBlank())
                .toList();
    }
}
