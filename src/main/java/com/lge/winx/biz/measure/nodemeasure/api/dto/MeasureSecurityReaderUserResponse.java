package com.lge.winx.biz.measure.nodemeasure.api.dto;

import com.lge.winx.biz.biznodes.api.dto.CodeNameResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Measure 보안 열람(reader) 한 명. Staffing 후보용 {@code StaffingUserResponse}와 달리 role·eligible 없음. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Measure 보안 열람 사용자")
public class MeasureSecurityReaderUserResponse {

    @Schema(description = "User id", example = "1001")
    private Long id;

    @Schema(description = "User name", example = "Hong Gil Dong")
    private String name;

    @Schema(description = "Email", example = "hong.gildong@lge.com")
    private String email;

    @Schema(description = "Department")
    private CodeNameResponse department;

    @Schema(description = "Legal entity")
    private CodeNameResponse legalEntity;

    @Schema(description = "Position")
    private CodeNameResponse position;
}
