package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.measure.approval.application.dto.OwnerTransferRequestItemDto;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureOwnerTransferRequestItemResponse;
import java.util.Map;

final class MeasureOwnerTransferRequestItemMapping {

    private MeasureOwnerTransferRequestItemMapping() {
    }

    static MeasureOwnerTransferRequestItemResponse toResponse(
            OwnerTransferRequestItemDto dto, Map<Long, User> userMap, Map<String, String> positionCodeToName) {
        MeasureOwnerTransferRequestItemResponse res = new MeasureOwnerTransferRequestItemResponse();
        res.setApprovalId(dto.getApprovalId());
        res.setMeasureId(dto.getMeasureId());
        res.setMeasureTrackingId(dto.getMeasureTrackingId());
        res.setMeasureName(dto.getMeasureName());

        User owner = dto.getMeasureOwnerId() != null ? userMap.get(dto.getMeasureOwnerId()) : null;
        res.setMeasureOwnerId(dto.getMeasureOwnerId());
        if (owner != null) {
            res.setMeasureOwnerName(owner.getName());
            res.setMeasureOwnerPositionCode(owner.getPositionCode());
            res.setMeasureOwnerPositionName(owner.getPositionCode() != null
                    ? positionCodeToName.get(owner.getPositionCode()) : null);
        }

        User toOwner = dto.getToOwnerId() != null ? userMap.get(dto.getToOwnerId()) : null;
        res.setToOwnerId(dto.getToOwnerId());
        if (toOwner != null) {
            res.setToOwnerName(toOwner.getName());
            res.setToOwnerPositionCode(toOwner.getPositionCode());
            res.setToOwnerPositionName(toOwner.getPositionCode() != null
                    ? positionCodeToName.get(toOwner.getPositionCode()) : null);
        }

        res.setRequestDate(dto.getRequestDate());
        res.setIsSecure(dto.getIsSecure());
        return res;
    }
}
