package com.lge.winx.common.application.port;

import com.lge.winx.common.api.dto.ComCodeResponse;
import com.lge.winx.common.api.dto.ComGroupCodeResponse;
import com.lge.winx.common.api.dto.CurrencyResponse;
import java.util.List;

public interface ComCodeQueryUseCase {

    List<ComCodeResponse> getCodesByGroupCode(String groupCode, String lang);

    List<ComGroupCodeResponse> getGroupCodes(String lang);

    List<ComCodeResponse> getLegalEntity(String lang);

    List<ComCodeResponse> getCostCenter(String lang);

    ComCodeResponse getLegalEntityByCode(String code, String lang);

    ComCodeResponse getCostCenterByCode(String code, String lang);

    List<CurrencyResponse> getCurrencyList(String lang);
}
