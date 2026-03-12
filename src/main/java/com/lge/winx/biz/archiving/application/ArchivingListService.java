package com.lge.winx.biz.archiving.application;

import com.lge.winx.biz.archiving.api.dto.ArchivingListRequest;
import com.lge.winx.biz.archiving.api.dto.ArchivingListResponse;
import com.lge.winx.biz.archiving.application.port.ArchivingListUseCase;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Archive 목록 조회 Service.
 *
 * <p>DB 테이블 구성 전 임시 하드코딩 데이터를 반환한다.
 * 실제 DB 연동 시 하드코딩 데이터 제거 후 Repository 호출로 교체할 것.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ArchivingListService implements ArchivingListUseCase {

    // TODO: DB 테이블 생성 후 Repository 주입으로 교체
    private static final List<ArchivingListResponse> MOCK_DATA = List.of(
            new ArchivingListResponse(1L, "2024년 1월 마감 Archive", LocalDateTime.of(2024, 2, 1, 10, 30, 0), "홍길동"),
            new ArchivingListResponse(2L, "2024년 2월 마감 Archive", LocalDateTime.of(2024, 3, 1, 9, 15, 0), "김철수"),
            new ArchivingListResponse(3L, "2024년 3월 마감 Archive", LocalDateTime.of(2024, 4, 1, 11, 20, 0), "이영희")
    );

    @Override
    public Page<ArchivingListResponse> getArchivingList(ArchivingListRequest request) {
        log.debug("Archive 목록 조회 요청 - keyword: {}, creator: {}, page: {}, size: {}",
                request.getKeyword(), request.getCreator(), request.getPage(), request.getSize());

        List<ArchivingListResponse> filtered = MOCK_DATA.stream()
                .filter(item -> matchesKeyword(item, request.getKeyword()))
                .filter(item -> matchesCreator(item, request.getCreator()))
                .collect(Collectors.toList());

        int page = request.getPage() != null ? request.getPage() : 0;
        int size = request.getSize() != null ? request.getSize() : 10;
        PageRequest pageRequest = PageRequest.of(page, size);

        int start = (int) pageRequest.getOffset();
        int end = Math.min(start + pageRequest.getPageSize(), filtered.size());

        // 요청 페이지가 데이터 범위를 벗어난 경우 빈 페이지 반환
        if (start >= filtered.size()) {
            return new PageImpl<>(List.of(), pageRequest, filtered.size());
        }

        List<ArchivingListResponse> pageContent = filtered.subList(start, end);
        return new PageImpl<>(pageContent, pageRequest, filtered.size());
    }

    /**
     * archiveName에 keyword가 포함되는지 검사 (대소문자 무시).
     */
    private boolean matchesKeyword(ArchivingListResponse item, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        return item.getArchiveName().toLowerCase().contains(keyword.toLowerCase());
    }

    /**
     * createdBy에 creator가 포함되는지 검사 (대소문자 무시).
     */
    private boolean matchesCreator(ArchivingListResponse item, String creator) {
        if (creator == null || creator.isBlank()) {
            return true;
        }
        return item.getCreatedBy().toLowerCase().contains(creator.toLowerCase());
    }
}
