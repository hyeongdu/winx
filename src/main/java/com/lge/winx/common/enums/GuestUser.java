package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum GuestUser {

    GUEST("0", 0L, "비회원");

    private final String subject;
    private final long id;
    private final String name;
}
