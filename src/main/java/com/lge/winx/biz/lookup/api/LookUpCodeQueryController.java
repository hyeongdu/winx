package com.lge.winx.biz.lookup.api;

import com.lge.winx.biz.lookup.api.dto.LookupCodeResponse;
import com.lge.winx.biz.lookup.api.dto.LookupCodeTreeNodeResponse;
import com.lge.winx.biz.lookup.application.port.LookUpCodeQueryUseCase;
import com.lge.winx.shared.logging.LogTraceAop;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = " V2 Lookup Code", description = "V2 메저 Lookup 코드 조회 API (Measure Type, Frequency, Account 등)")
@RestController
@RequestMapping("/v2/lookup")
@RequiredArgsConstructor
@LogTraceAop(printParam = true)
public class LookUpCodeQueryController {

    private final LookUpCodeQueryUseCase lookUpCodeQueryUseCase;

    @Operation(summary = "Measure Type 목록 조회", description = "Measure Type(과제유형) 코드 목록을 반환합니다. lang으로 한글/영문 명칭을 선택할 수 있습니다.")
    @GetMapping("/measure-type")
    public BaseResDto<List<LookupCodeResponse>> getMeasureType(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko")
            @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        List<LookupCodeResponse> result = lookUpCodeQueryUseCase.getMeasureType(lang);
        return BaseResDto.success(result);
    }

    @Operation(summary = "Measure Frequency 목록 조회", description = "Measure Frequency(빈도) 코드 목록을 반환합니다.")
    @GetMapping("/measure-frequency")
    public BaseResDto<List<LookupCodeResponse>> getMeasureFrequency(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko")
            @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        List<LookupCodeResponse> result = lookUpCodeQueryUseCase.getMeasureFrequency(lang);
        return BaseResDto.success(result);
    }

    @Operation(summary = "Measure Customized 목록 조회", description = "Measure Customized(특화구분) 코드 목록을 반환합니다.")
    @GetMapping("/measure-customized")
    public BaseResDto<List<LookupCodeResponse>> getMeasureCustomized(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko")
            @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        List<LookupCodeResponse> result = lookUpCodeQueryUseCase.getMeasureCustomized(lang);
        return BaseResDto.success(result);
    }

    @Operation(summary = "Measure Account 계층 목록 조회", description = "Measure Account(계정) 코드를 parent_code 기준 계층 구조로 반환합니다. 활성(is_active=true) 계정만 조회합니다.")
    @GetMapping("/measure-account")
    public BaseResDto<List<LookupCodeTreeNodeResponse>> getMeasureAccount(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko")
            @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        List<LookupCodeTreeNodeResponse> result = lookUpCodeQueryUseCase.getMeasureAccount(lang);
        return BaseResDto.success(result);
    }

    @Operation(summary = "Measure Account 계층 목록 조회 (isActive 필터)", description = "Measure Account(계정) 코드를 parent_code 기준 계층 구조로 반환합니다. isActive 미입력 시 전체, true: 활성만, false: 비활성만 조회.")
    @GetMapping("/measure-account/by-active")
    public BaseResDto<List<LookupCodeTreeNodeResponse>> getMeasureAccountByActive(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko")
            @RequestParam(name = "lang", defaultValue = "ko") String lang,
            @Parameter(description = "활성 여부 (미입력: 전체, true: 활성만, false: 비활성만)")
            @RequestParam(name = "isActive", required = false) Boolean isActive) {
        List<LookupCodeTreeNodeResponse> result = lookUpCodeQueryUseCase.getMeasureAccount(lang, isActive);
        return BaseResDto.success(result);
    }


}
