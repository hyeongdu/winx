package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class NodePermanentDeleteRequest {

    @NotNull
    @Schema(description = "Business ID", example = "1")
    private Long businessId;

    @NotEmpty
    @Schema(description = "Delete history IDs to permanently delete", example = "[1, 2]")
    private List<Long> historyIds;
}
