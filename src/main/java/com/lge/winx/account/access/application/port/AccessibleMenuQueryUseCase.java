package com.lge.winx.account.access.application.port;

import com.lge.winx.account.access.application.dto.AccessibleMenuTreeDto;
import java.util.List;

public interface AccessibleMenuQueryUseCase {

    List<AccessibleMenuTreeDto> getAccessibleMenuTree(Long userId, Long businessId);
}
