package com.lge.winx.common.application.port;

import com.lge.winx.common.api.dto.ComCodeItemDto;
import com.lge.winx.common.api.dto.ComGroupCodeItemDto;
import java.util.List;

public interface CommonQueryUseCase {

    List<ComCodeItemDto> getCodesByGroupCode(String groupCode);

    List<ComGroupCodeItemDto> getGroupCodes();
}
