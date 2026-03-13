package com.lge.winx.biz.biznodes.application.dto;

public record BusinessCreateCommand(
        String businessName,
        Boolean isHidden
) {
}
