package com.lge.winx.old.feature.user.dto;


import lombok.Getter;

@Getter
public class LoginResponse {
    private String id;
    private String name;
    private String email;
    private String roleCode;
    private TmpUserDto oldUser;


    public LoginResponse(UserDto dto) {
        this.id = dto.getId();
        this.name = dto.getName();
        this.email = dto.getEmail();
        this.roleCode = dto.getRoleCode();
        this.oldUser = dto.getOldUser();
    }
}
