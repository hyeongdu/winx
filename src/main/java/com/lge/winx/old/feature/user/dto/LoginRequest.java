package com.lge.winx.old.feature.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "로그인 요청")
public class LoginRequest {

    @Schema(description = "임시 ID (새로운 아이디)", example = "1", defaultValue = "1")
    private Long tmpId;

    @Schema(description = "로그인 ID", example = "admin", defaultValue = "admin")
    private String id;

    @Schema(description = "비밀번호", example = "1", defaultValue = "1")
    private String password;
}
