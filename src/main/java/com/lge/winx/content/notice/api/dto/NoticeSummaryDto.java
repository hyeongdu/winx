package com.lge.winx.content.notice.api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@ToString
public class NoticeSummaryDto {
    private Long id;
    private String title;
    private LocalDate startDate;
    private LocalDate endDate;
    private Boolean isActive;
    private String regName;
    private LocalDateTime regDtm;
    private List<String> roles;
}
