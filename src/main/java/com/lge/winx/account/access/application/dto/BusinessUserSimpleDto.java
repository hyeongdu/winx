package com.lge.winx.account.access.application.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class BusinessUserSimpleDto {
    private final Long id;
    private final String name;
    private final String positionName;
}
