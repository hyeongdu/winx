package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.springframework.web.bind.annotation.RequestParam;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "NodeMeasure list request")
@ToString
public class NodeMeasureListRequest {

    @Schema(description = "언어 (ko: 한글, en: 영문)", example = "ko")
    private String lang = "ko";

    @Schema(description = "Page number (0-based)", example = "0")
    private Integer page = 0;

    @Schema(description = "Page size", example = "20")
    private Integer size = 20;

    @Schema(description = "Sort", example = "regDtm,desc")
    private String sort = "regDtm,desc";

    @Schema(description = "Module ID", example = "101")
    private Long moduleId;
//
//    @Schema(description = "Workstream ID", example = "201")
//    private Long workstreamId;
//
//    @Schema(description = "Project ID", example = "301")
//    private Long projectId;
//
//    @Schema(description = "Initiative ID", example = "401")
//    private Long initiativeId;
//
//    @Schema(description = "Owner ID", example = "10001")
//    private Long ownerId;
//
//    @Schema(description = "Department ID", example = "501")
//    private Long departmentId;
}
