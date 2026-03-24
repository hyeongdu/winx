package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "Potential 수정 이력 Detail 요약")
public class PotentialDetailSummaryResponse {

    @Schema(description = "기준 연도")
    private Integer year;

    @Schema(description = "변경된 월 목록 (예: Jan, Feb, Dec)")
    private List<String> changedMonths;

    public static PotentialDetailSummaryResponse from(MeasurePotentialDetailHistory entity) {
        List<String> changedMonths = new ArrayList<>();
        if (Boolean.TRUE.equals(entity.getIsChangedJan())) changedMonths.add("Jan");
        if (Boolean.TRUE.equals(entity.getIsChangedFeb())) changedMonths.add("Feb");
        if (Boolean.TRUE.equals(entity.getIsChangedMar())) changedMonths.add("Mar");
        if (Boolean.TRUE.equals(entity.getIsChangedApr())) changedMonths.add("Apr");
        if (Boolean.TRUE.equals(entity.getIsChangedMay())) changedMonths.add("May");
        if (Boolean.TRUE.equals(entity.getIsChangedJun())) changedMonths.add("Jun");
        if (Boolean.TRUE.equals(entity.getIsChangedJul())) changedMonths.add("Jul");
        if (Boolean.TRUE.equals(entity.getIsChangedAug())) changedMonths.add("Aug");
        if (Boolean.TRUE.equals(entity.getIsChangedSep())) changedMonths.add("Sep");
        if (Boolean.TRUE.equals(entity.getIsChangedOct())) changedMonths.add("Oct");
        if (Boolean.TRUE.equals(entity.getIsChangedNov())) changedMonths.add("Nov");
        if (Boolean.TRUE.equals(entity.getIsChangedDec())) changedMonths.add("Dec");
        return PotentialDetailSummaryResponse.builder()
                .year(entity.getYear())
                .changedMonths(changedMonths)
                .build();
    }
}
