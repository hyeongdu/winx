package com.lge.winx.account.access.persistence.port;

import com.lge.winx.account.access.persistence.entity.SystemUserAuthority;
import java.util.List;

public interface SystemUserAuthorityQueryPort {

    List<SystemUserAuthority> findByUserCodeAndResponsibilityOptionCode(String userCode, String responsibilityOptionCode);

    List<SystemUserAuthority> findByUserCode(String userCode);
}
