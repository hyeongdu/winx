package com.lge.winx.account.user.api;

import com.lge.winx.account.user.api.dto.UserInfoResponse;
import com.lge.winx.account.user.application.port.UserInfoQueryUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v2/users")
@RequiredArgsConstructor
public class UserInfoController {

    private final UserInfoQueryUseCase userInfoQueryUseCase;

    @GetMapping("/me")
    public UserInfoResponse getUserInfo(@RequestParam(name = "lang", defaultValue = "ko") String lang) {
        return userInfoQueryUseCase.getUserInfo(lang);
    }

}
