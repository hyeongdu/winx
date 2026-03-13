package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.api.dto.BusinessCreateResponse;
import com.lge.winx.biz.biznodes.application.dto.BusinessCreateCommand;
import org.springframework.web.multipart.MultipartFile;

public interface BusinessCreateUseCase {
    BusinessCreateResponse create(BusinessCreateCommand command, MultipartFile image);
}
