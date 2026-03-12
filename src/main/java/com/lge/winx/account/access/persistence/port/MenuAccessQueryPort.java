package com.lge.winx.account.access.persistence.port;

import com.lge.winx.account.access.application.dto.AccessibleMenuDto;
import java.util.List;

public interface MenuAccessQueryPort {

    List<AccessibleMenuDto> findAccessibleMenusByRoleCode(String roleCode);
}
