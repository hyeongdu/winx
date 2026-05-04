package com.lge.winx.biz.measure.shared.persistence.dto;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class NodeMeasureListItemDto {
    private Long id;
    private String trackingId;
    private String name;
    private String measureLevelCode;
    private String measureStatusCode;
    private Long measureOwnerId;
    private String departmentCode;
    private String currencyCode;
    private MeasureSubmissionBriefDto submission;
    private List<MeasureTaskBriefDto> tasks;
    private LocalDateTime regDtm;
    private LocalDateTime updDtm;
    /** node_measure.is_secure */
    private Boolean isSecure;
}
