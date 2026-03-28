package com.lge.winx.attachment.application.port;

import com.lge.winx.attachment.application.dto.AttachmentMetadataDto;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.core.io.Resource;

/**
 * 첨부파일 조회 관련 유스케이스다.
 *
 * <p>다른 BE 서비스나 컨트롤러는 `attachTypeCode` 와 `refId` 만 넘기면 되고,
 * 실제 메타데이터 조회, 파일 경로 해석, 파일 로드, 예외 처리는 구현체 내부에서 캡슐화한다.
 */
public interface AttachmentQueryUseCase {

    /**
     * 특정 첨부 타입과 참조 ID 기준으로 현재 활성 첨부 메타데이터 1건을 조회한다.
     *
     * <p>파일 자체가 아니라 attachment 테이블에 저장된 메타데이터가 필요할 때 사용한다.
     * 예를 들어 파일명, 첨부 ID, 상대 경로 등의 정보가 필요한 경우에 적합하다.
     *
     * @param attachTypeCode 첨부 타입 코드
     * @param refId 업무 데이터의 참조 ID
     * @return 활성 첨부 메타데이터 1건, 없으면 empty
     */
    Optional<AttachmentMetadataDto> findActive(String attachTypeCode, Long refId);

    /**
     * 특정 첨부 타입과 참조 ID 기준으로 현재 활성 첨부 메타데이터 전체를 조회한다.
     *
     * @param attachTypeCode 첨부 타입 코드
     * @param refId 업무 데이터의 참조 ID
     * @return 활성 첨부 메타데이터 목록 (최신순)
     */
    List<AttachmentMetadataDto> findAllActive(String attachTypeCode, Long refId);

    /**
     * 첨부 ID 기준으로 현재 활성 첨부 메타데이터 1건을 조회한다.
     *
     * @param attachmentId attachment.id
     * @return 활성 첨부 메타데이터 1건, 없으면 empty
     */
    Optional<AttachmentMetadataDto> findActiveById(Long attachmentId);

    /**
     * 여러 참조 ID 중 현재 활성 첨부가 존재하는 refId 목록만 한 번에 조회한다.
     *
     * <p>목록 화면에서 이미지나 첨부 존재 여부만 빠르게 확인할 때 사용한다.
     * 실제 파일을 읽지 않고 존재 여부만 판단한다.
     *
     * @param attachTypeCode 첨부 타입 코드
     * @param refIds 업무 데이터의 참조 ID 목록
     * @return 활성 첨부가 존재하는 refId 집합
     */
    Set<Long> findActiveRefIds(String attachTypeCode, Collection<Long> refIds);

    /**
     * 특정 첨부 타입과 참조 ID 기준으로 현재 활성 첨부의 실제 파일 바이트를 읽어온다.
     *
     * <p>다른 BE 서비스가 내부 처리용으로 파일 내용을 직접 사용해야 할 때 호출한다.
     * 예를 들어 ARCHIVING JSON 파일을 읽어 파싱하는 경우에 적합하다.
     *
     * @param attachTypeCode 첨부 타입 코드
     * @param refId 업무 데이터의 참조 ID
     * @return 실제 파일 바이트
     * @throws com.lge.winx.shared.exception.CustomApiException 활성 첨부가 없거나 파일을 읽을 수 없으면 예외 발생
     */
    byte[] loadActiveBytes(String attachTypeCode, Long refId);

    /**
     * 특정 첨부 타입과 참조 ID 기준으로 현재 활성 첨부의 Resource 를 로드한다.
     *
     * <p>파일 다운로드 응답이나 이미지 응답처럼 Resource 형태가 필요한 경우에 사용한다.
     * 다른 호출부는 메타데이터를 먼저 조회할 필요 없이 바로 파일 응답용 Resource 를 얻을 수 있다.
     *
     * @param attachTypeCode 첨부 타입 코드
     * @param refId 업무 데이터의 참조 ID
     * @return 실제 파일 Resource
     * @throws com.lge.winx.shared.exception.CustomApiException 활성 첨부가 없거나 파일을 읽을 수 없으면 예외 발생
     */
    Resource loadActiveResource(String attachTypeCode, Long refId);

    /**
     * 첨부 ID 기준으로 현재 활성 첨부의 Resource 를 로드한다.
     *
     * @param attachmentId attachment.id
     * @return 실제 파일 Resource
     */
    Resource loadActiveResourceById(Long attachmentId);
}
