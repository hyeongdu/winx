package com.lge.winx.fx.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "FX Rate 관리 저장 요청 (범사업/전사)")
public class FxRateManageCompanyCommandRequest {

    @NotNull(message = "year는 필수값입니다.")
    @Schema(description = "연도", example = "2029", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer year;

    @NotNull
    @Size(min = 1, max = 4, message = "items는 1~4건입니다.")
    @Valid
    @Schema(description = "통화쌍별 월별 환율 (허용: USD-KRW, EUR-KRW, KRW-USD, KRW-EUR)")
    private List<FxRateManageItemRequest> items;
}
