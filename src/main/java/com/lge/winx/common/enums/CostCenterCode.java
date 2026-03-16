package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Cost Center 기본 코드 (Mass Upload 등에서 시트 값이 없을 때 사용).
 */
@Getter
@RequiredArgsConstructor
public enum CostCenterCode {

    /** IL1/IL2 단계에서 시트에 Cost Center(또는 Department) 값이 없을 때 사용하는 기본 코드 */
    NOT_APPLIED("CC0001"),
    ;

    private final String code;
}
