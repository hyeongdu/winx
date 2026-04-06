package com.lge.winx.biz.archiving.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.biz.archiving.api.dto.ArchivingListRequest;
import com.lge.winx.biz.archiving.api.dto.ArchivingListResponse;
import com.lge.winx.biz.archiving.application.port.ArchivingListUseCase;
import com.lge.winx.attachment.application.port.AttachmentQueryUseCase;
import com.lge.winx.biz.archiving.persistence.entity.Archiving;
import com.lge.winx.common.enums.AttachmentTypeCode;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Archive 조회 서비스 서비스 구현체.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ArchivingListService implements ArchivingListUseCase {

    private final com.lge.winx.biz.archiving.persistence.port.ArchivingQueryPort archivingQueryPort;
    private final AttachmentQueryUseCase attachmentQueryUseCase;
    private final com.fasterxml.jackson.databind.ObjectMapper objectMapper;
    private final UserExistenceUseCase userExistenceUseCase;

    @Override
    public org.springframework.data.domain.Page<ArchivingListResponse> getArchivingList(ArchivingListRequest request) {
        log.debug("Archive 목록 조회 요청 - nodeBusinessId: {}, keyword: {}, creator: {}, page: {}, size: {}",
                request.getNodeBusinessId(), request.getKeyword(), request.getCreator(), request.getPage(), request.getSize());

        int page = request.getPage() != null ? request.getPage() : 0;
        int size = request.getSize() != null ? request.getSize() : 10;
        org.springframework.data.domain.PageRequest pageRequest = org.springframework.data.domain.PageRequest.of(page, size);

        org.springframework.data.domain.Page<com.lge.winx.biz.archiving.persistence.entity.Archiving> archivingPage =
                archivingQueryPort.findArchivingList(request.getNodeBusinessId(), request.getKeyword(), request.getCreator(), pageRequest);

        Map<String, String> regNameByRegId = resolveRegNames(archivingPage.getContent());

        return archivingPage.map(entity -> new ArchivingListResponse(
                entity.getId(),
                entity.getName(),
                entity.getRegDtm(),
                regNameByRegId.getOrDefault(entity.getRegId(), entity.getRegId()),
                entity.getCaptureForecastYear(),
                entity.getCaptureForecastMonth(),
                entity.getIsCaptured()
        ));
    }

    @Override
    public ArchivingListResponse getArchivingDetail(Long archivingId) {
        log.debug("Archive 상세 조회 요청 - archivingId: {}", archivingId);

        com.lge.winx.biz.archiving.persistence.entity.Archiving entity = archivingQueryPort.findById(archivingId);
        if (entity == null) {
            throw new RuntimeException("해당 아카이브 정보를 찾을 수 없습니다. ID: " + archivingId);
        }

        String regName = resolveRegName(entity.getRegId());
        return new ArchivingListResponse(
                entity.getId(),
                entity.getName(),
                entity.getRegDtm(),
                regName,
                entity.getCaptureForecastYear(),
                entity.getCaptureForecastMonth(),
                entity.getIsCaptured()
        );
    }

    @Override
    public com.lge.winx.biz.archiving.api.dto.ArchivingExcelDataResponse getArchivingExcelData(Long archivingId) {
        log.debug("Archive 엑셀 데이터 조회 요청 - archivingId: {}", archivingId);

        com.lge.winx.biz.archiving.persistence.entity.Archiving entity = archivingQueryPort.findById(archivingId);
        if (entity == null) {
            throw new RuntimeException("해당 아카이브 정보를 찾을 수 없습니다. ID: " + archivingId);
        }

        try {
            // 첨부파일 시스템에서 JSON 바이트 로드
            byte[] snapshotBytes = attachmentQueryUseCase.loadActiveBytes(AttachmentTypeCode.ARCHIVING.getCode(), archivingId);
            
            if (snapshotBytes == null || snapshotBytes.length == 0) {
                log.warn("Archive 데이터가 비어있습니다. ID: {}", archivingId);
                return new com.lge.winx.biz.archiving.api.dto.ArchivingExcelDataResponse();
            }

            return objectMapper.readValue(snapshotBytes, com.lge.winx.biz.archiving.api.dto.ArchivingExcelDataResponse.class);
        } catch (com.lge.winx.shared.exception.CustomApiException e) {
            log.warn("Archive 첨부파일을 찾을 수 없습니다. ID: {}", archivingId);
            return new com.lge.winx.biz.archiving.api.dto.ArchivingExcelDataResponse();
        } catch (Exception e) {
            log.error("Archive 데이터 로드/파싱 실패 - ID: {}", archivingId, e);
            throw new RuntimeException("Archive 데이터 로드 중 오류가 발생했습니다.", e);
        }
    }

    private Map<String, String> resolveRegNames(List<Archiving> entities) {
        List<Long> userIds = entities.stream()
                .map(Archiving::getRegId)
                .filter(Objects::nonNull)
                .map(id -> {
                    try { return Long.parseLong(id); }
                    catch (NumberFormatException e) { return null; }
                })
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }

        return userExistenceUseCase.findAllById(userIds).stream()
                .collect(Collectors.toMap(
                        user -> String.valueOf(user.getId()),
                        user -> user.getName() != null && !user.getName().isBlank()
                                ? user.getName() : String.valueOf(user.getId())));
    }

    private String resolveRegName(String regId) {
        if (regId == null) return null;
        try {
            Long userId = Long.parseLong(regId);
            return userExistenceUseCase.findById(userId)
                    .map(user -> user.getName() != null && !user.getName().isBlank()
                            ? user.getName() : regId)
                    .orElse(regId);
        } catch (NumberFormatException e) {
            return regId;
        }
    }
}
