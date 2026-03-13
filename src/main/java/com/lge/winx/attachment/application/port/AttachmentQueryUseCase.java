package com.lge.winx.attachment.application.port;

import com.lge.winx.attachment.application.dto.AttachmentMetadataDto;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import org.springframework.core.io.Resource;

/**
 * 첨부파일 조회용 유스케이스.
 * 메타데이터 조회와 실제 파일 로드를 분리해서 제공한다.
 */
public interface AttachmentQueryUseCase {

    /**
     * 특정 첨부 유형 + 참조 ID 기준으로 현재 활성 첨부 1건을 조회한다.
     * 중복 데이터가 있으면 서비스 구현체의 정렬 기준에 따라 대표 1건을 반환한다.
     *
     * 사용 예:
     * - 사업 상세/이미지 조회 전 메타데이터 확인
     *
     * @param attachTypeCode 첨부 유형 코드
     * @param refId 업무 데이터의 참조 ID
     * @return 활성 첨부 메타데이터, 없으면 empty
     */
    Optional<AttachmentMetadataDto> findActive(String attachTypeCode, Long refId);

    /**
     * 여러 refId 중 "현재 활성 첨부가 존재하는 refId" 목록만 한 번에 조회한다.
     * 목록 화면에서 이미지 존재 여부만 빠르게 판단할 때 사용한다.
     *
     * 사용 예:
     * - 사업 카드 목록에서 이미지 URL 세팅 여부 판단
     *
     * @param attachTypeCode 첨부 유형 코드
     * @param refIds 업무 데이터 참조 ID 목록
     * @return 활성 첨부가 있는 refId 집합
     */
    Set<Long> findActiveRefIds(String attachTypeCode, Collection<Long> refIds);

    /**
     * 메타데이터에 해당하는 실제 파일 리소스를 로드한다.
     * 보통 {@link #findActive(String, Long)} 결과를 넘겨서 다운로드/이미지 응답에 사용한다.
     *
     * 사용 예:
     * - 사업 카드 이미지 API에서 Resource 응답 생성
     *
     * @param metadata 활성 첨부 메타데이터
     * @return 실제 파일 리소스, 없으면 empty
     */
    Optional<Resource> loadActiveResource(AttachmentMetadataDto metadata);
}
