package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "User reference (id/name)")
public class UserRefResponse {

    @Schema(description = "User ID", example = "10001")
    private Long id;

    @Schema(description = "User name", example = "Owner")
    private String name;
}
