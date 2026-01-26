package com.lge.winx.account.bookmark.api;

import com.lge.winx.account.bookmark.api.dto.RegisterBookmarkRequest;
import com.lge.winx.account.bookmark.application.port.RegisterBookMarkUseCase;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.res.BaseResDto;
import com.lge.winx.shared.exception.CustomApiException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/account/bookmarks")
@RequiredArgsConstructor
public class MyBookController {

    private final RegisterBookMarkUseCase registerBookMarkUseCase;

    @PostMapping
    public BaseResDto<Object> register(@Valid @RequestBody RegisterBookmarkRequest request) {

        if(true)
            throw new CustomApiException(BaseErrorCode.ETC_ERROR);

        String memberNo = "1";

        registerBookMarkUseCase.register(memberNo, request);
        return BaseResDto.success();
    }
}
