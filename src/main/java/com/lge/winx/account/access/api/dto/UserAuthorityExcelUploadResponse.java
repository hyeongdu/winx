package com.lge.winx.account.access.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "User Information 엑셀 업로드 응답")
public class UserAuthorityExcelUploadResponse {

    @Schema(description = "엑셀에서 읽은 전체 요청 row 수", example = "10")
    private Integer requestedRowCount;

    @Schema(description = "실제 처리 가능한 row 수", example = "8")
    private Integer eligibleRowCount;

    @Schema(description = "실제 등록 처리 성공 row 수", example = "7")
    private Integer processedRowCount;

    @Schema(description = "제외된 row 수", example = "3")
    private Integer excludedRowCount;

    @Schema(description = "제외된 row 목록")
    private List<ExcludedRow> excludedRows = new ArrayList<>();

    public static UserAuthorityExcelUploadResponse of(
            int requestedRowCount,
            int eligibleRowCount,
            int processedRowCount,
            List<ExcludedRow> excludedRows
    ) {
        UserAuthorityExcelUploadResponse response = new UserAuthorityExcelUploadResponse();
        response.setRequestedRowCount(requestedRowCount);
        response.setEligibleRowCount(eligibleRowCount);
        response.setProcessedRowCount(processedRowCount);
        response.setExcludedRows(excludedRows == null ? new ArrayList<>() : excludedRows);
        response.setExcludedRowCount(response.getExcludedRows().size());
        return response;
    }

    @Getter
    @Setter
    @Schema(description = "제외된 업로드 row 정보")
    public static class ExcludedRow {

        @Schema(description = "엑셀 row 번호", example = "3")
        private Integer rowNo;

        @Schema(description = "사업명", example = "Korea Sales")
        private String businessName;

        @Schema(description = "이메일", example = "hong@lg.com")
        private String email;

        @Schema(description = "역할 코드", example = "05")
        private String roleCode;

        @Schema(
                description = "제외 사유 코드",
                example = "BUSINESS_NOT_FOUND",
                allowableValues = {
                        "BUSINESS_NAME_REQUIRED",
                        "BUSINESS_NOT_FOUND",
                        "BUSINESS_MISMATCH",
                        "INVALID_REQUEST",
                        "USER_INFORMATION_INVALID_EMAIL_FORMAT",
                        "USER_INFORMATION_ROLE_CODE_INVALID",
                        "USER_INFORMATION_IAM_USER_NOT_FOUND",
                        "USER_INFORMATION_IAM_ORGANIZATION_NOT_FOUND",
                        "USER_INFORMATION_DEPARTMENT_MAPPING_NOT_FOUND",
                        "USER_INFORMATION_LEGAL_ENTITY_MAPPING_NOT_FOUND",
                        "USER_INFORMATION_POSITION_MAPPING_NOT_FOUND",
                        "USER_INFORMATION_DUPLICATE_AUTHORITY_MAPPING",
                        "USER_INFORMATION_IAM_ORGANIZATION_ID_INVALID",
                        "NODE_BUSINESS_NOT_FOUND",
                        "UNEXPECTED_ERROR"
                })
        private String reasonCode;

        @Schema(description = "제외 사유 메시지", example = "활성 사업명을 찾을 수 없습니다.")
        private String reasonMessage;

        public static ExcludedRow of(
                Integer rowNo,
                String businessName,
                String email,
                String roleCode,
                String reasonCode,
                String reasonMessage
        ) {
            ExcludedRow item = new ExcludedRow();
            item.setRowNo(rowNo);
            item.setBusinessName(businessName);
            item.setEmail(email);
            item.setRoleCode(roleCode);
            item.setReasonCode(reasonCode);
            item.setReasonMessage(reasonMessage);
            return item;
        }
    }
}
