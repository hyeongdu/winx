package com.lge.winx.biz.archiving.application;

import com.lge.winx.biz.archiving.api.dto.ArchivingCreateResponse;
import com.lge.winx.biz.archiving.api.dto.CreateArchivingRequest;
import com.lge.winx.biz.archiving.application.port.ArchivingCreateUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Archive 생성 Service.
 *
 * <p>DB 테이블 구성 전 임시로 id=4를 하드코딩하여 반환한다.
 * 실제 DB 연동 시 하드코딩 데이터 제거 후 Repository save 호출로 교체할 것.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ArchivingCreateService implements ArchivingCreateUseCase {

    // TODO: DB 테이블 생성 후 Repository 주입 및 실제 저장 로직으로 교체
    private static final Long MOCK_CREATED_ID = 4L;

    @Override
    public ArchivingCreateResponse createArchiving(CreateArchivingRequest request) {
        log.info("Archive 생성 요청 - archiveName: {}", request.getArchiveName());

        // TODO: 실제 DB 저장 로직으로 교체
        return new ArchivingCreateResponse(MOCK_CREATED_ID, request.getArchiveName());
    }
}
