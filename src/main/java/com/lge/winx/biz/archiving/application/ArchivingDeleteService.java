package com.lge.winx.biz.archiving.application;

import com.lge.winx.attachment.application.port.AttachmentCommandUseCase;
import com.lge.winx.biz.archiving.application.port.ArchivingDeleteUseCase;
import com.lge.winx.biz.archiving.persistence.entity.Archiving;
import com.lge.winx.biz.archiving.persistence.repository.ArchivingRepository;
import com.lge.winx.biz.measure.actfcsnap.application.port.MeasureAnnualForecastSnapshotDeleteUseCase;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ArchivingDeleteService implements ArchivingDeleteUseCase {

    private final ArchivingRepository archivingRepository;
    private final AttachmentCommandUseCase attachmentCommandUseCase;
    private final MeasureAnnualForecastSnapshotDeleteUseCase measureAnnualForecastSnapshotDeleteUseCase;

    @Override
    public void deleteArchiving(Long archivingId) {
        log.info("Archive 삭제 요청 - archivingId: {}", archivingId);

        Archiving archiving = archivingRepository.findById(archivingId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ARCHIVING_NOT_FOUND, "id: " + archivingId));

        String updId = ContextInfoUtil.getContextMemberNoToString();
        attachmentCommandUseCase.removeActive(AttachmentTypeCode.ARCHIVING.getCode(), archivingId, updId);
        archivingRepository.deleteById(archivingId);

        if (Boolean.TRUE.equals(archiving.getIsCaptured())
                && archiving.getCaptureForecastYear() != null
                && archiving.getCaptureForecastMonth() != null) {
            measureAnnualForecastSnapshotDeleteUseCase.delete(
                    archiving.getNodeBusinessId(),
                    Integer.parseInt(archiving.getCaptureForecastYear()),
                    Integer.parseInt(archiving.getCaptureForecastMonth())
            );
        }

        log.info("Archive 삭제 완료 - archivingId: {}", archivingId);
    }
}
