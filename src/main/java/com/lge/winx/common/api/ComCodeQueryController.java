package com.lge.winx.common.api;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.MeasureLevelItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureLevelQueryUseCase;
import com.lge.winx.common.api.dto.ComCodeResponse;
import com.lge.winx.common.api.dto.ComGroupCodeResponse;
import com.lge.winx.common.api.dto.CurrencyResponse;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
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

@Tag(name = "V2 Common Code", description = "V2 공통코드 조회 API (com_code, group-code, Legal Entity, Cost Center)")
@RestController
@RequestMapping("/v2/common")
@RequiredArgsConstructor
public class ComCodeQueryController {

    private final ComCodeQueryUseCase comCodeQueryUseCase;
    private final MeasureLevelQueryUseCase measureLevelQueryUseCase;

    @Operation(summary = "공통코드 목록 조회", description = "groupCode에 해당하는 com_code 목록을 반환합니다. lang으로 한글/영문 명칭을 선택할 수 있습니다.")
    @GetMapping("/code")
    public BaseResDto<List<ComCodeResponse>> getCodes(
            @Parameter(description = "그룹 코드 (com_group_code)", example = "measure_status_code") @RequestParam("groupCode") String groupCode,
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko") @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        List<ComCodeResponse> result = comCodeQueryUseCase.getCodesByGroupCode(groupCode, lang);
        return BaseResDto.success(result);
    }

    @Operation(summary = "그룹코드 목록 조회", description = "com_group_code 목록을 반환합니다. lang으로 한글/영문 명칭을 선택할 수 있습니다.")
    @GetMapping("/group-code")
    public BaseResDto<List<ComGroupCodeResponse>> getGroupCodes(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko") @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        List<ComGroupCodeResponse> result = comCodeQueryUseCase.getGroupCodes(lang);
        return BaseResDto.success(result);
    }

    @Operation(summary = "Legal Entity 목록 조회", description = "Legal Entity(법인) 코드 목록을 반환합니다. lang으로 한글/영문 명칭을 선택할 수 있습니다.")
    @GetMapping("/legal-entity")
    public BaseResDto<List<ComCodeResponse>> getLegalEntity(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko") @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        List<ComCodeResponse> result = comCodeQueryUseCase.getLegalEntity(lang);
        return BaseResDto.success(result);
    }

    @Operation(summary = "Cost Center 목록 조회", description = "Cost Center(코스트센터) 코드 목록을 반환합니다. lang으로 한글/영문 명칭을 선택할 수 있습니다.")
    @GetMapping("/cost-center")
    public BaseResDto<List<ComCodeResponse>> getCostCenter(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko") @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        List<ComCodeResponse> result = comCodeQueryUseCase.getCostCenter(lang);
        return BaseResDto.success(result);
    }

    @Operation(summary = "통화 목록 조회", description = "통화 목록을 반환합니다. lang으로 한글/영문 명칭을 선택할 수 있습니다.")
    @GetMapping("/currency")
    public BaseResDto<List<CurrencyResponse>> getCurrencyList(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko") @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        List<CurrencyResponse> result = comCodeQueryUseCase.getCurrencyList(lang);
        return BaseResDto.success(result);
    }

    @Operation(summary = "Measure Level 목록 조회", description = "measure_level 테이블의 code, levelup_action_name, gate_level_name 목록을 반환합니다. (is_active=true, code 오름차순)")
    @GetMapping("/measure-level")
    public BaseResDto<List<MeasureLevelItemResponse>> getMeasureLevelList() {
        List<MeasureLevelItemResponse> result = measureLevelQueryUseCase.getMeasureLevelList();
        return BaseResDto.success(result);
    }
}
