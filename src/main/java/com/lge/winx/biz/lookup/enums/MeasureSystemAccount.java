package com.lge.winx.biz.lookup.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;


@Getter
@RequiredArgsConstructor
public enum MeasureSystemAccount {

    /** Non-Operating Profit - 부모 계정  */
    NON_OPERATING("AC0006", "Non-Operating Profit"),
    /** Non-Operating Profit - 자식 계정 */
    NON_OPERATING_CHILD("AC0051", "Non-Operating Profit"),
    ;

    private final String code;
    private final String description;


    public static List<String> getCodes() {
        return Arrays.stream(values())
                .map(MeasureSystemAccount::getCode)
                .collect(Collectors.toList());
    }
}

