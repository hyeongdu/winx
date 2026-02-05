package com.lge.winx.old.feature.user.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserDto {
    private String id;
    private String name;
    private String email;
    private String accessToken;
    private String refreshToken;
    private Long expirationTime; // milliseconds
    private TmpUserDto oldUser;
    private String roleCode;

}
