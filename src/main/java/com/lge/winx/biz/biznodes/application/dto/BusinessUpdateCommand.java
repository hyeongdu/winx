package com.lge.winx.biz.biznodes.application.dto;

public record BusinessUpdateCommand(
        Long businessId,
        String businessName,
        Boolean isHidden,
        Boolean removeImage
) {
}
