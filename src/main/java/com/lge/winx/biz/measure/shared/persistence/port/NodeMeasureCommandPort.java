package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureCreateCommand;

public interface NodeMeasureCommandPort {
    Long save(NodeMeasureCreateCommand command, String regId);
    void updateName(Long measureId, String name, String updId);
    void updateStaffing(Long measureId,
                        Long pmoId,
                        Long moduleLeaderId,
                        Long moduleControllerId,
                        Long boardCoachId,
                        Long measureOwnerId,
                        String updId);
}
