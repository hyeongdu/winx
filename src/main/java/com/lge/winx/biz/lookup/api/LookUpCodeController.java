package com.lge.winx.biz.lookup.api;

import com.lge.winx.biz.lookup.api.dto.LookupCodeDto;
import com.lge.winx.biz.lookup.api.dto.MeasurePeriodItemDto;
import com.lge.winx.biz.lookup.application.port.LookUpCodeUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v2/lookup")
@RequiredArgsConstructor
public class LookUpCodeController {

    private final LookUpCodeUseCase lookUpCodeUseCase;

    @GetMapping("/measure-type")
    public BaseResDto<List<LookupCodeDto>> getMeasureType(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko")
            @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        List<LookupCodeDto> result = lookUpCodeUseCase.getMeasureType(lang);
        return BaseResDto.success(result);
    }

    @GetMapping("/measure-frequency")
    @Hidden
    public BaseResDto<List<LookupCodeDto>> getMeasureFrequency(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko")
            @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        List<LookupCodeDto> result = lookUpCodeUseCase.getMeasureFrequency(lang);
        return BaseResDto.success(result);
    }

    @GetMapping("/measure-customized")
    @Hidden
    public BaseResDto<List<LookupCodeDto>> getMeasureCustomized(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko")
            @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        List<LookupCodeDto> result = lookUpCodeUseCase.getMeasureCustomized(lang);
        return BaseResDto.success(result);
    }

    @GetMapping("/measure-account")
    @Hidden
    public BaseResDto<List<LookupCodeDto>> getMeasureAccount(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko")
            @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        List<LookupCodeDto> result = lookUpCodeUseCase.getMeasureAccount(lang);
        return BaseResDto.success(result);
    }

    @GetMapping("/measure-period")
    public BaseResDto<List<MeasurePeriodItemDto>> getMeasurePeriod() {
        List<MeasurePeriodItemDto> result = lookUpCodeUseCase.getMeasurePeriod();
        return BaseResDto.success(result);
    }
}
