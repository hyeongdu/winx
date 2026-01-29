package com.lge.winx.old.feature.user.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequest {


    //새로운 아이디
    private Long tmpId;

    private String id;
    private String password;
}
