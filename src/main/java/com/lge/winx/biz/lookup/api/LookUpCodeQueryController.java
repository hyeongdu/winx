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

    @Operation(summary = "Measure Type 목록 조회", description = "Measure Type(과제유형) 코드 목록. lang 필수. isActive 미입력 시 전체, nodeBusinessId 옵션, Fallback: 비즈니스 전용 → 마스터.")
    @GetMapping("/measure-type")
    public BaseResDto<List<LookupCodeResponse>> getMeasureType(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko")
            @RequestParam(name = "lang", defaultValue = "ko") String lang,
            @Parameter(description = "사업 ID (옵션, 미입력 시 전사 기준)")
            @RequestParam(name = "nodeBusinessId", required = false) Long nodeBusinessId,
            @Parameter(description = "활성 여부 (true: 활성만, false: 비활성만, 미입력 시 전체)")
            @RequestParam(name = "isActive", required = false) Boolean isActive) {
        List<LookupCodeResponse> result = lookUpCodeQueryUseCase.getMeasureType(lang, nodeBusinessId, isActive);
        return BaseResDto.success(result);
    }

    @Operation(summary = "Measure Frequency 목록 조회", description = "Measure Frequency(빈도) 코드 목록. isActive 미입력 시 전체, nodeBusinessId 옵션, Fallback 적용.")
    @GetMapping("/measure-frequency")
    public BaseResDto<List<LookupCodeResponse>> getMeasureFrequency(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko")
            @RequestParam(name = "lang", defaultValue = "ko") String lang,
            @Parameter(description = "사업 ID (옵션)")
            @RequestParam(name = "nodeBusinessId", required = false) Long nodeBusinessId,
            @Parameter(description = "활성 여부 (true: 활성만, false: 비활성만, 미입력 시 전체)")
            @RequestParam(name = "isActive", required = false) Boolean isActive) {
        List<LookupCodeResponse> result = lookUpCodeQueryUseCase.getMeasureFrequency(lang, nodeBusinessId, isActive);
        return BaseResDto.success(result);
    }

    @Operation(summary = "Measure Customized 목록 조회", description = "Measure Customized(특화구분) 코드 목록. isActive 미입력 시 전체, nodeBusinessId 옵션, Fallback 적용.")
    @GetMapping("/measure-customized")
    public BaseResDto<List<LookupCodeResponse>> getMeasureCustomized(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko")
            @RequestParam(name = "lang", defaultValue = "ko") String lang,
            @Parameter(description = "사업 ID (옵션)")
            @RequestParam(name = "nodeBusinessId", required = false) Long nodeBusinessId,
            @Parameter(description = "활성 여부 (true: 활성만, false: 비활성만, 미입력 시 전체)")
            @RequestParam(name = "isActive", required = false) Boolean isActive) {
        List<LookupCodeResponse> result = lookUpCodeQueryUseCase.getMeasureCustomized(lang, nodeBusinessId, isActive);
        return BaseResDto.success(result);
    }

    @Operation(summary = "Measure Account 계층 목록 조회", description = "Measure Account(계정) 계층 구조. isActive 미입력 시 전체, nodeBusinessId 옵션, Fallback 적용.")
    @GetMapping("/measure-account")
    public BaseResDto<List<LookupCodeTreeNodeResponse>> getMeasureAccount(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko")
            @RequestParam(name = "lang", defaultValue = "ko") String lang,
            @Parameter(description = "사업 ID (옵션)")
            @RequestParam(name = "nodeBusinessId", required = false) Long nodeBusinessId,
            @Parameter(description = "활성 여부 (true: 활성만, false: 비활성만, 미입력 시 전체)")
            @RequestParam(name = "isActive", required = false) Boolean isActive) {
        List<LookupCodeTreeNodeResponse> result = lookUpCodeQueryUseCase.getMeasureAccount(lang, nodeBusinessId, isActive);
        return BaseResDto.success(result);
    }

    @Operation(summary = "Measure Account 계층 목록 조회 (시스템 코드 제외)", description = "Not Applicable·기타 KPI 제외. nodeBusinessId 옵션, Fallback 적용. isActive: true=활성만, false=비활성만, 미입력=전체.")
    @GetMapping("/measure-account/exclude-system-codes")
    public BaseResDto<List<LookupCodeTreeNodeResponse>> getMeasureAccountExcludeSystemCodes(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko")
            @RequestParam(name = "lang", defaultValue = "ko") String lang,
            @Parameter(description = "활성 여부 (true: 활성만, false: 비활성만, 미입력 시 전체)")
            @RequestParam(name = "isActive", required = false) Boolean isActive,
            @Parameter(description = "사업 ID (옵션)")
            @RequestParam(name = "nodeBusinessId", required = false) Long nodeBusinessId) {
        List<LookupCodeTreeNodeResponse> result = lookUpCodeQueryUseCase.getMeasureAccountExcludeSystemCodes(lang, nodeBusinessId, isActive);
        return BaseResDto.success(result);
    }

    @Operation(summary = "Measure OH Account 계층 목록 조회", description = "OH(Overhead)용 Measure Account 계층 구조. isActive 미입력 시 전체, nodeBusinessId 옵션, Fallback 적용.")
    @GetMapping("/measure-oh-account")
    public BaseResDto<List<LookupCodeTreeNodeResponse>> getMeasureOhAccount(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko")
            @RequestParam(name = "lang", defaultValue = "ko") String lang,
            @Parameter(description = "사업 ID (옵션)")
            @RequestParam(name = "nodeBusinessId", required = false) Long nodeBusinessId,
            @Parameter(description = "활성 여부 (true: 활성만, false: 비활성만, 미입력 시 전체)")
            @RequestParam(name = "isActive", required = false) Boolean isActive) {
        List<LookupCodeTreeNodeResponse> result = lookUpCodeQueryUseCase.getMeasureOhAccount(lang, nodeBusinessId, isActive);
        return BaseResDto.success(result);
    }
}
