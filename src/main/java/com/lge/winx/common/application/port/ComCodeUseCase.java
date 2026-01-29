package com.lge.winx.common.application.port;

import com.lge.winx.common.api.dto.ComCodeDto;
import com.lge.winx.common.api.dto.ComGroupCodeDto;
import java.util.List;

public interface ComCodeUseCase {

    List<ComCodeDto> getCodesByGroupCode(String groupCode, String lang);

    List<ComGroupCodeDto> getGroupCodes(String lang);

    List<ComCodeDto> getLegalEntity(String lang);

    List<ComCodeDto> getCostCenter(String lang);
}
