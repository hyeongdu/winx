package com.lge.winx.biz.measure.nodemeasure.api.mapper;

import com.lge.winx.biz.biznodes.api.dto.CodeNameResponse;
import com.lge.winx.biz.biznodes.application.dto.UserStaffingDto;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSecurityReaderUserResponse;

public final class MeasureSecurityStaffingUserMapper {

    private MeasureSecurityStaffingUserMapper() {
    }

    /** Reader 행: 열람 권한 표시용 (role·eligible 없음) */
    public static MeasureSecurityReaderUserResponse toReaderRow(UserStaffingDto u) {
        if (u == null) {
            return null;
        }
        return new MeasureSecurityReaderUserResponse(
                u.getUserId(),
                u.getUserName(),
                u.getEmail(),
                codeName(u.getDepartmentCode(), u.getDepartmentName()),
                codeName(u.getLegalEntityCode(), u.getLegalEntityName()),
                codeName(u.getPositionCode(), u.getPositionName()));
    }

    private static CodeNameResponse codeName(String code, String name) {
        if ((code == null || code.isBlank()) && (name == null || name.isBlank())) {
            return null;
        }
        return new CodeNameResponse(code, name);
    }
}
