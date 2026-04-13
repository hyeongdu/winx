package com.lge.winx.account.access.api.mapper;

import com.lge.winx.account.access.api.dto.UserBusinessContextResponse;
import com.lge.winx.account.access.application.dto.UserStaffingCandidateDto;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class UserStaffingCandidateResponseMapper {

    private UserStaffingCandidateResponseMapper() {
    }

    public static List<UserBusinessContextResponse> toSortedResponses(List<UserStaffingCandidateDto> candidates) {
        Collator collator = Collator.getInstance(Locale.KOREAN);
        return candidates.stream()
                .sorted(Comparator.comparing(
                        UserStaffingCandidateDto::getUserName, Comparator.nullsLast(collator)))
                .map(UserStaffingCandidateResponseMapper::toResponse)
                .toList();
    }

    private static UserBusinessContextResponse toResponse(UserStaffingCandidateDto dto) {
        return new UserBusinessContextResponse(
                dto.getUserId(),
                dto.getUserName(),
                dto.getRoleCode(),
                dto.getRoleName(),
                dto.getDepartmentCode(),
                dto.getDepartmentName(),
                dto.getLegalEntityCode(),
                dto.getLegalEntityName(),
                dto.getPositionCode(),
                dto.getPositionName());
    }
}
