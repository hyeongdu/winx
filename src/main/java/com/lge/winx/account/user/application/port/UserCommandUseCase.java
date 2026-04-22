package com.lge.winx.account.user.application.port;

import com.lge.winx.account.user.application.dto.SystemUserSaveCommand;
import com.lge.winx.account.user.persistence.entity.User;

public interface UserCommandUseCase {

    User save(SystemUserSaveCommand command);
}
