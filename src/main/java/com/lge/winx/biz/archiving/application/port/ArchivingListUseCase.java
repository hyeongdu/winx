package com.lge.winx.biz.archiving.application.port;

import com.lge.winx.biz.archiving.api.dto.ArchivingListRequest;
import com.lge.winx.biz.archiving.api.dto.ArchivingListResponse;
import org.springframework.data.domain.Page;

/**
 * Archive 목록 조회 UseCase.
 */
public interface ArchivingListUseCase {

    /**
     * Archive 목록을 페이징·필터 조건으로 조회한다.
     *
     * @param request 검색 조건(keyword, creator) 및 페이징 정보(page, size)
     * @return Archive 목록 페이지
     */
    Page<ArchivingListResponse> getArchivingList(ArchivingListRequest request);

    /**
     * Archive 단건 상세 정보를 조회한다.
     *
     * @param archivingId Archive ID
     * @return Archive 상세 정보
     */
    ArchivingListResponse getArchivingDetail(Long archivingId);

    com.lge.winx.biz.archiving.api.dto.ArchivingExcelDataResponse getArchivingExcelData(Long archivingId);
}
