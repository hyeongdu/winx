package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.api.dto.BusinessCardResponse;
import java.util.List;

public interface BusinessCardQueryUseCase {
    List<BusinessCardResponse> getBusinessCards();
}
