package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.api.dto.BusinessUpdateResponse;
import com.lge.winx.biz.biznodes.application.dto.BusinessUpdateCommand;
import org.springframework.web.multipart.MultipartFile;

public interface BusinessUpdateUseCase {
    BusinessUpdateResponse update(BusinessUpdateCommand command, MultipartFile image);
}
