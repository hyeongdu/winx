package com.lge.winx.account.access.application.port;

import com.lge.winx.account.access.application.dto.CreateUserAuthorityCommand;
import com.lge.winx.account.access.application.dto.UserAuthorityDetailDto;

public interface UserAuthorityCommandUseCase {

    UserAuthorityDetailDto createUserAuthority(Long businessId, CreateUserAuthorityCommand command);
}
