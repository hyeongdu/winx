package com.lge.winx.biz.archiving.application.port;

import com.lge.winx.biz.archiving.api.dto.ArchivingCreateResponse;
import com.lge.winx.biz.archiving.api.dto.CreateArchivingRequest;

/**
 * Archive 생성 UseCase.
 */
public interface ArchivingCreateUseCase {

    /**
     * 새로운 Archive를 생성한다.
     *
     * @param request Archive 이름 등 생성 정보
     * @return 생성된 Archive의 ID 및 이름
     */
    ArchivingCreateResponse createArchiving(CreateArchivingRequest request);
}
