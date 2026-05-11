package com.lge.winx.account.access.api.dto;

import com.lge.winx.account.access.application.dto.UserAuthorityListItemDto;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "User Information Excel download item")
public class UserAuthorityExcelListItemResponse {

    @Schema(description = "User ID", example = "1")
    private final Long userId;

    @Schema(description = "User name", example = "Hong Gil Dong")
    private final String userName;

    @Schema(description = "Email", example = "hong@lg.com")
    private final String email;

    @Schema(description = "Secondary email", example = "hong.secondary@lg.com")
    private final String secondaryEmail;

    @Schema(description = "Legal entity name", example = "LGE")
    private final String legalEntityName;

    @Schema(description = "Department name", example = "Business Innovation Team")
    private final String departmentName;

    @Schema(description = "Position name", example = "Manager")
    private final String positionName;

    @Schema(description = "Business ID", example = "1")
    private final Long businessId;

    @Schema(description = "Business name", example = "Business Task")
    private final String businessName;

    @Schema(description = "Role code", example = "05")
    private final String roleCode;

    @Schema(description = "Role name", example = "PMO")
    private final String roleName;

    @Schema(description = "Remarks", example = "Created from IAM")
    private final String remarks;

    @Schema(description = "Registered date time")
    private final LocalDateTime regDtm;

    public static UserAuthorityExcelListItemResponse from(UserAuthorityListItemDto dto) {
        return UserAuthorityExcelListItemResponse.builder()
                .userId(dto.getUserId())
                .userName(dto.getUserName())
                .email(dto.getEmail())
                .secondaryEmail(dto.getSecondaryEmail())
                .legalEntityName(dto.getLegalEntityName())
                .departmentName(dto.getDepartmentName())
                .positionName(dto.getPositionName())
                .businessId(dto.getBusinessId())
                .businessName(dto.getBusinessName())
                .roleCode(dto.getRoleCode())
                .roleName(dto.getRoleName())
                .remarks(dto.getRemarks())
                .regDtm(dto.getRegDtm())
                .build();
    }
}
