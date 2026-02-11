package com.lge.winx.biz.biznodes.application.dto;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class NodeDeleteHistorySearchCommand {
    private final Long businessId;
    private final String keyword;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final Integer page;
    private final Integer size;
}
