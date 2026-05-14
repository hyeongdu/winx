package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.attachment.application.dto.AttachmentMetadataDto;
import com.lge.winx.attachment.application.dto.AttachmentSaveCommand;
import com.lge.winx.attachment.application.port.AttachmentCommandUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureAssumptionAttachmentUploadUseCase;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional
public class NodeMeasureAssumptionAttachmentUploadService implements NodeMeasureAssumptionAttachmentUploadUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final AttachmentCommandUseCase attachmentCommandUseCase;

    @Override
    public List<Long> upload(Long measureId, List<MultipartFile> files) {
        // 1. 필수값 검증 (measureId, files 비어있지 않음)
        validateRequest(measureId, files);
        String regId = ContextInfoUtil.getContextMemberNoToString();
        if (!StringUtils.hasText(regId)) {
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED);
        }

        // 2. NodeMeasureQueryPort.findById() → Measure 존재 확인
        nodeMeasureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND));

        // 3. 파일별 AttachmentCommandUseCase.saveUpload() → attachment_type_code=02(ASSUMPTION_OF_MEASURE)로 저장
        return files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .map(file -> attachmentCommandUseCase.saveUpload(
                        new AttachmentSaveCommand(
                                AttachmentTypeCode.ASSUMPTION_OF_MEASURE.getCode(),
                                measureId,
                                regId),
                        file))
                .map(AttachmentMetadataDto::id)
                .toList();
    }

    private void validateRequest(Long measureId, List<MultipartFile> files) {
        if (measureId == null || files == null || files.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        boolean hasAtLeastOneFile = files.stream().anyMatch(file -> file != null && !file.isEmpty());
        if (!hasAtLeastOneFile) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
    }
}
