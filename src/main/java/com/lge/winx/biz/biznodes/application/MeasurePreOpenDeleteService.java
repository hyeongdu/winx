package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.application.port.MeasurePreOpenDeleteUseCase;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.port.NodeDeleteQueryPort;
import com.lge.winx.biz.biznodes.persistence.repository.NodeMeasurePreOpenDeleteRepository;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasurePreOpenDeleteService implements MeasurePreOpenDeleteUseCase {

    private static final String DELETED_NAME_SUFFIX_PREFIX = "__DELETED__";
    private static final int DELETED_NAME_SUFFIX_UUID_LENGTH = 8;
    private static final int MEASURE_NAME_MAX_LENGTH = 200;

    private final NodeDeleteQueryPort nodeDeleteQueryPort;
    private final NodeMeasurePreOpenDeleteRepository nodeMeasurePreOpenDeleteRepository;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'NODE_TREE_DELETE')")
    public int delete(Long businessId, Long initiativeId) {
        if (businessId == null || initiativeId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }

        NodeInitiative initiative = nodeDeleteQueryPort.findInitiativeById(initiativeId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_DELETE_NOT_FOUND));
        if (!businessId.equals(initiative.getNodeBusinessId())) {
            throw new CustomApiException(BaseErrorCode.NODE_DELETE_BUSINESS_MISMATCH);
        }

        List<NodeMeasure> measures = nodeMeasurePreOpenDeleteRepository.findByNodeInitiativeIdAndIsActiveTrue(initiativeId);
        if (measures.isEmpty()) {
            log.info("===> [MeasurePreOpenDelete] no active measures. businessId={}, initiativeId={}",
                    businessId, initiativeId);
            return 0;
        }

        String updId = ContextInfoUtil.getContextMemberNoToString();
        LocalDateTime updDtm = AppClock.nowDateTime();
        log.info("===> [MeasurePreOpenDelete] start. businessId={}, initiativeId={}, targetCount={}",
                businessId, initiativeId, measures.size());

        for (NodeMeasure measure : measures) {
            measure.setIsActive(false);
            measure.setName(buildDeletedName(measure.getName()));
            measure.setUpdId(updId);
            measure.setUpdDtm(updDtm);
        }

        log.info("===> [MeasurePreOpenDelete] done. businessId={}, initiativeId={}, deletedCount={}",
                businessId, initiativeId, measures.size());
        return measures.size();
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
