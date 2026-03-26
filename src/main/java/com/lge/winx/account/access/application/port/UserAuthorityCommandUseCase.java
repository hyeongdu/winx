package com.lge.winx.account.access.application.port;

import com.lge.winx.account.access.application.dto.CreateUserAuthorityCommand;
import com.lge.winx.account.access.application.dto.UserAuthorityDetailDto;
import com.lge.winx.account.access.api.dto.UserAuthorityExcelUploadResponse;
import org.springframework.web.multipart.MultipartFile;

public interface UserAuthorityCommandUseCase {

    UserAuthorityDetailDto createUserAuthority(Long businessId, CreateUserAuthorityCommand command);

    UserAuthorityExcelUploadResponse uploadAdminUserAuthoritiesExcel(MultipartFile file);

    UserAuthorityExcelUploadResponse uploadBusinessUserAuthoritiesExcel(Long businessId, MultipartFile file);
}
