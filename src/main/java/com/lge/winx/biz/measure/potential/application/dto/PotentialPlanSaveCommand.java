package com.lge.winx.biz.measure.potential.application.dto;

import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PotentialPlanSaveCommand {

    private Long potentialPlanId;
    private String accountCode;
    private String accountName;
    private Integer trackingId;
    private List<PotentialPlanDetailSaveCommand> detailList;
}
