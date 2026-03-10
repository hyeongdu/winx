package com.lge.winx.biz.freezing.api.dto.response;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class FreezingOverallResponse {
    private LocalDateTime startDate;
    private LocalDateTime endDate;
}
