package com.lge.winx.account.access.api.dto;

import com.lge.winx.account.access.application.dto.UserAuthorityDetailDto;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "User Information 등록/수정 상세 응답")
public class UserAuthorityDetailResponse {

    @Schema(description = "사용자 ID", example = "1")
    private final Long userId;

    @Schema(description = "사용자명", example = "홍길동")
    private final String userName;

    @Schema(description = "이메일", example = "hong@lg.com")
    private final String email;

    @Schema(description = "추가 이메일", example = "hong.secondary@lg.com")
    private final String secondaryEmail;

    @Schema(description = "법인명", example = "LG전자")
    private final String legalEntityName;

    @Schema(description = "부서명", example = "사업개선팀")
    private final String departmentName;

    @Schema(description = "직급명", example = "책임")
    private final String positionName;

    @Schema(description = "사업 ID", example = "1")
    private final Long businessId;

    @Schema(description = "사업명", example = "전사 고정비 효율화 Task")
    private final String businessName;

    @Schema(description = "역할 코드", example = "05")
    private final String roleCode;

    @Schema(description = "역할명", example = "PMO")
    private final String roleName;

    @Schema(description = "비고", example = "IAM에서 자동 등록")
    private final String remarks;

    @Schema(description = "등록일시")
    private final LocalDateTime regDtm;

    @Schema(description = "수정일시")
    private final LocalDateTime updDtm;

    public static UserAuthorityDetailResponse from(UserAuthorityDetailDto dto) {
        return UserAuthorityDetailResponse.builder()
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
                .updDtm(dto.getUpdDtm())
                .build();
    }
}
