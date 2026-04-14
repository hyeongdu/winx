package com.lge.winx.biz.archiving.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.archiving.api.dto.ArchivingListRequest;
import com.lge.winx.biz.archiving.api.dto.ArchivingListResponse;
import com.lge.winx.biz.archiving.application.port.ArchivingListUseCase;
import com.lge.winx.attachment.application.port.AttachmentQueryUseCase;
import com.lge.winx.biz.archiving.persistence.entity.Archiving;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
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

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ArchivingListService implements ArchivingListUseCase {

    private final com.lge.winx.biz.archiving.persistence.port.ArchivingQueryPort archivingQueryPort;
    private final AttachmentQueryUseCase attachmentQueryUseCase;
    private final com.fasterxml.jackson.databind.ObjectMapper objectMapper;
    private final UserExistenceUseCase userExistenceUseCase;
    private final ComCodeQueryUseCase comCodeQueryUseCase;

    @Override
    public org.springframework.data.domain.Page<ArchivingListResponse> getArchivingList(ArchivingListRequest request) {
        log.debug("Archive 목록 조회 요청 - nodeBusinessId: {}, keyword: {}, creator: {}, page: {}, size: {}",
                request.getNodeBusinessId(), request.getKeyword(), request.getCreator(), request.getPage(), request.getSize());

        int page = request.getPage() != null ? request.getPage() : 0;
        int size = request.getSize() != null ? request.getSize() : 10;
        org.springframework.data.domain.PageRequest pageRequest = org.springframework.data.domain.PageRequest.of(page, size);

        org.springframework.data.domain.Page<Archiving> archivingPage =
                archivingQueryPort.findArchivingList(request.getNodeBusinessId(), request.getKeyword(), request.getCreator(), pageRequest);

        Map<String, User> regUserByRegId = resolveRegUsers(archivingPage.getContent());
        Map<String, String> positionNameByCode = resolvePositionNames();

        return archivingPage.map(entity -> {
            User user = regUserByRegId.get(entity.getRegId());
            String createdBy = user != null && user.getName() != null && !user.getName().isBlank()
                    ? user.getName() : entity.getRegId();
            String creatorPosition = user != null
                    ? positionNameByCode.getOrDefault(user.getPositionCode(), user.getPositionCode())
                    : null;
            ArchivingListResponse response = new ArchivingListResponse(
                    entity.getId(),
                    entity.getName(),
                    entity.getRegDtm(),
                    createdBy,
                    entity.getCaptureForecastYear(),
                    entity.getCaptureForecastMonth(),
                    entity.getIsCaptured());
            response.setCreatorPosition(creatorPosition);
            return response;
        });
    }

    @Override
    public ArchivingListResponse getArchivingDetail(Long archivingId) {
        log.debug("Archive 상세 조회 요청 - archivingId: {}", archivingId);

        Archiving entity = archivingQueryPort.findById(archivingId);
        if (entity == null) {
            throw new RuntimeException("해당 아카이브 정보를 찾을 수 없습니다. ID: " + archivingId);
        }

        Map<String, String> positionNameByCode = resolvePositionNames();
        User user = resolveRegUser(entity.getRegId());
        String regName = user != null && user.getName() != null && !user.getName().isBlank()
                ? user.getName() : entity.getRegId();
        String creatorPosition = user != null
                ? positionNameByCode.getOrDefault(user.getPositionCode(), user.getPositionCode())
                : null;
        ArchivingListResponse response = new ArchivingListResponse(
                entity.getId(),
                entity.getName(),
                entity.getRegDtm(),
                regName,
                entity.getCaptureForecastYear(),
                entity.getCaptureForecastMonth(),
                entity.getIsCaptured());
        response.setCreatorPosition(creatorPosition);
        return response;
    }

    @Override
    public com.lge.winx.biz.archiving.api.dto.ArchivingExcelDataResponse getArchivingExcelData(Long archivingId) {
        log.debug("Archive 엑셀 데이터 조회 요청 - archivingId: {}", archivingId);

        Archiving entity = archivingQueryPort.findById(archivingId);
        if (entity == null) {
            throw new RuntimeException("해당 아카이브 정보를 찾을 수 없습니다. ID: " + archivingId);
        }

        try {
            byte[] snapshotBytes = attachmentQueryUseCase.loadActiveBytes(AttachmentTypeCode.ARCHIVING.getCode(), archivingId);

            if (snapshotBytes == null || snapshotBytes.length == 0) {
                log.warn("Archive 데이터가 비어있습니다. ID: {}", archivingId);
                return new com.lge.winx.biz.archiving.api.dto.ArchivingExcelDataResponse();
            }

            com.lge.winx.biz.archiving.api.dto.ArchivingExcelDataResponse result =
                    objectMapper.readValue(snapshotBytes, com.lge.winx.biz.archiving.api.dto.ArchivingExcelDataResponse.class);
            log.info("Archive 엑셀 데이터 역직렬화 완료 - archivingId={}, measureTab={}, potentialTabKrw={}, potentialTabUsd={}, potentialTabEur={}, taskTab={}, fxTab={}, submissionTab={}, monthlySubmissionTab={}",
                    archivingId,
                    result.getMeasureTab() == null ? "null" : result.getMeasureTab().size(),
                    result.getPotentialTabKrw() == null ? "null" : result.getPotentialTabKrw().size(),
                    result.getPotentialTabUsd() == null ? "null" : result.getPotentialTabUsd().size(),
                    result.getPotentialTabEur() == null ? "null" : result.getPotentialTabEur().size(),
                    result.getTaskTab() == null ? "null" : result.getTaskTab().size(),
                    result.getFxTab() == null ? "null" : result.getFxTab().size(),
                    result.getSubmissionTab() == null ? "null" : result.getSubmissionTab().size(),
                    result.getMonthlySubmissionTab() == null ? "null" : result.getMonthlySubmissionTab().size());
            return result;
        } catch (com.lge.winx.shared.exception.CustomApiException e) {
            log.warn("Archive 첨부파일을 찾을 수 없습니다. ID: {}", archivingId);
            return new com.lge.winx.biz.archiving.api.dto.ArchivingExcelDataResponse();
        } catch (Exception e) {
            log.error("Archive 데이터 로드/파싱 실패 - ID: {}", archivingId, e);
            throw new RuntimeException("Archive 데이터 로드 중 오류가 발생했습니다.", e);
        }
    }

    private Map<String, User> resolveRegUsers(List<Archiving> entities) {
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
                .collect(Collectors.toMap(user -> String.valueOf(user.getId()), user -> user));
    }

    private User resolveRegUser(String regId) {
        if (regId == null) return null;
        try {
            return userExistenceUseCase.findById(Long.parseLong(regId)).orElse(null);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Map<String, String> resolvePositionNames() {
        return comCodeQueryUseCase.getPositions("en").stream()
                .collect(Collectors.toMap(
                        com.lge.winx.common.api.dto.ComCodeResponse::getCode,
                        com.lge.winx.common.api.dto.ComCodeResponse::getName,
                        (a, b) -> a));
    }
}
