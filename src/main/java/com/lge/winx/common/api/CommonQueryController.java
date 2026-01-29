package com.lge.winx.common.api;

import com.lge.winx.common.api.dto.ComCodeItemDto;
import com.lge.winx.common.api.dto.ComGroupCodeItemDto;
import com.lge.winx.common.application.port.CommonQueryUseCase;
import com.lge.winx.shared.res.BaseResDto;

import io.swagger.v3.oas.annotations.Hidden;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v2/common")
@RequiredArgsConstructor
@Hidden
public class CommonQueryController {

    private final CommonQueryUseCase commonQueryUseCase;

    @GetMapping("/codes")
    public BaseResDto<List<ComCodeItemDto>> getCodes(
            @RequestParam("groupCode") String groupCode) {
        return BaseResDto.success(commonQueryUseCase.getCodesByGroupCode(groupCode));
    }

    @GetMapping("/group-codes")
    public BaseResDto<List<ComGroupCodeItemDto>> getGroupCodes() {
        return BaseResDto.success(commonQueryUseCase.getGroupCodes());
    }
}
