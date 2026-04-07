package com.lge.winx.content.notice.api.dto;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@ToString
public class NoticeTopSummaryDto {
    private Long id;
    private String title;
    private String regName;
    private String regPosition;
    private LocalDateTime regDtm;
}
