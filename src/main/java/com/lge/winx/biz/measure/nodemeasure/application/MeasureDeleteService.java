package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureDeleteUseCase;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class MeasureDeleteService implements MeasureDeleteUseCase {

    private static final String DELETED_NAME_SUFFIX_PREFIX = "__DELETED__";
    private static final int DELETED_NAME_SUFFIX_UUID_LENGTH = 8;
    private static final int MEASURE_NAME_MAX_LENGTH = 200;

    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;

    @Override
    public void delete(Long businessId, Long measureId) {
        String creatorId = ContextInfoUtil.getContextMemberNoToString();
        if (businessId == null || measureId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        NodeMeasure measure = nodeMeasureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND));
        if (!businessId.equals(measure.getNodeBusinessId())) {
            throw new CustomApiException(BaseErrorCode.NODE_UPDATE_BUSINESS_MISMATCH);
        }
        if (Boolean.FALSE.equals(measure.getIsActive())) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        nodeMeasureCommandPort.updateIsActive(businessId, measureId, false, creatorId);
    }

    @Override
    public void permanentDelete(Long businessId, Long measureId, String updId, LocalDateTime updDtm) {
        NodeMeasure measure = nodeMeasureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_NOT_FOUND));
        if (!businessId.equals(measure.getNodeBusinessId())) {
            throw new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_BUSINESS_MISMATCH);
        }
        measure.setName(buildDeletedName(measure.getName()));
        measure.setIsActive(false);
        measure.setUpdId(updId);
        measure.setUpdDtm(updDtm);
    }

    private String buildDeletedName(String originalName) {
        String suffix = DELETED_NAME_SUFFIX_PREFIX + UUID.randomUUID().toString().replace("-", "")
                .substring(0, DELETED_NAME_SUFFIX_UUID_LENGTH);
        String safeName = originalName == null ? "MEASURE" : originalName;
        int maxBaseLength = Math.max(0, MEASURE_NAME_MAX_LENGTH - suffix.length());
        String baseName = safeName.length() > maxBaseLength ? safeName.substring(0, maxBaseLength) : safeName;
        return baseName + suffix;
    }
}
