package com.lge.winx.account.bookmark.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RegisterBookmarkRequest {

    @NotBlank
    private String menuCode;
}
