package com.lge.winx.account.access.persistence.port;

import com.lge.winx.account.access.persistence.entity.UserAuthority;
import java.util.List;

public interface UserAuthorityQueryPort {

    List<UserAuthority> findByUserCodeAndResponsibilityOptionCode(String userCode, String responsibilityOptionCode);
}
