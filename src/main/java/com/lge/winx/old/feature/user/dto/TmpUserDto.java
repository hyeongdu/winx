package com.lge.winx.old.feature.user.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TmpUserDto {
    private String id;
    private String name;
    private String email;
    private String company;
    private String department;
    private String permissionCode;
    private String permissionName;
    private String token;
    private Long expirationTime; // milliseconds
    private Boolean hasExistingSession; // 기존 세션 존재 여부
}
