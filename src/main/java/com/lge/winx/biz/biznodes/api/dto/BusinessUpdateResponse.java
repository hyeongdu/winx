package com.lge.winx.biz.biznodes.api.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class BusinessUpdateResponse {
    private Long businessId;
    private String businessName;
    private Boolean isHidden;
    private String imageUrl;
    private LocalDateTime updatedAt;
}
