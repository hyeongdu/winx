package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureCreateCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureTemporarySaveCommand;
import java.time.LocalDateTime;

public interface NodeMeasureCommandPort {
    Long save(NodeMeasureCreateCommand command, String regId);

    void updateTemporaryForIL0(Long measureId, NodeMeasureTemporarySaveCommand command, String updId);

    void updateTemporaryForIL1(Long measureId, String measureCustomizedCode, String measureFrequencyCode, String measureAccountCode, String description, String assumptionOfMeasure, String currencyCode, String updId);

    void updateForIL2(Long businessId,
                      Long measureId,
                      String measureCustomizedCode,
                      String measureFrequencyCode,
                      String description,
                      String assumptionOfMeasure,
                      String updId);

    void updateName(Long measureId, String name, String updId);

    void updateMeasureOwnerId(Long nodeMeasureId, Long measureOwnerId, String updId);

    void updateStaffing(Long measureId,
                        Boolean isAuthInheritanceDetached,
                        Long pmoId,
                        Long moduleLeaderId,
                        Long moduleControllerId,
                        Long boardCoachId,
                        String updId);

    void updateIsActive(Long businessId, Long measureId, boolean isActive, String updId);

    void updateIsSecure(Long businessId, Long measureId, boolean isSecure, String updId);

    void updateRealizationComment(Long measureId, String realizationComment, Long updId);
}
