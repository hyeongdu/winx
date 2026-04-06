package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.api.dto.ModuleMeasureTypesResponse;
import org.springframework.lang.Nullable;

public interface ModuleMeasureTypeQueryUseCase {

    @Nullable
    ModuleMeasureTypesResponse getModuleMeasureTypes(Long moduleId, String lang);
}
