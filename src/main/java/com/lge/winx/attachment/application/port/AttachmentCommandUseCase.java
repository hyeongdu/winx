package com.lge.winx.attachment.application.port;

import com.lge.winx.attachment.application.dto.AttachmentMetadataDto;
import com.lge.winx.attachment.application.dto.AttachmentSaveCommand;
import com.lge.winx.attachment.application.dto.GeneratedFileCommand;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

/**
 * 첨부파일 저장/교체 관련 명령 유스케이스다.
 */
public interface AttachmentCommandUseCase {

    /**
     * 새로운 업로드 파일을 저장한다.
     *
     * <p>기존 활성 첨부는 건드리지 않으므로 최초 등록 시나리오에 사용한다.
     * 예를 들어 사업 생성 시 사업카드 이미지를 처음 저장할 때 적합하다.
     *
     * @param command 첨부 유형, 참조 ID, 등록자 ID
     * @param file 업로드 파일
     * @return 저장된 첨부 메타데이터
     */
    AttachmentMetadataDto saveUpload(AttachmentSaveCommand command, MultipartFile file);

    /**
     * 현재 활성 첨부를 새로운 업로드 파일로 교체한다.
     *
     * <p>새 파일 저장이 완료된 뒤 기존 활성 첨부를 soft delete 처리한다.
     * 예를 들어 사업카드 배경 이미지를 변경할 때 사용한다.
     *
     * @param command 첨부 유형, 참조 ID, 등록자 ID
     * @param file 업로드 파일
     * @return 저장된 새 첨부 메타데이터
     */
    AttachmentMetadataDto replaceActiveUpload(AttachmentSaveCommand command, MultipartFile file);

    /**
     * 서버 내부에서 생성한 파일을 첨부로 저장한다.
     *
     * <p>사용자 업로드 파일이 아니므로 MultipartFile 업로드 검증은 타지 않고,
     * 생성 파일 전용 최소 검증만 수행한 뒤 저장한다.
     *
     * <p>현재는 ARCHIVING 스냅샷 JSON 생성 후 저장하는 시나리오를 기준으로 사용한다.
     *
     * @param command 첨부 유형, 참조 ID, 등록자 ID, 원본 파일명, 생성 파일 바이트
     * @return 저장된 첨부 메타데이터
     */
    AttachmentMetadataDto saveGeneratedFile(GeneratedFileCommand command);

    /**
     * 현재 활성 첨부를 soft delete 처리한다.
     *
     * <p>실제 파일을 즉시 물리 삭제하지 않고 attachment 메타데이터만 비활성화한다.
     * 예를 들어 사업카드 편집 화면에서 배경 이미지를 제거할 때 사용한다.
     * 제거할 활성 첨부가 없어도 예외 없이 no-op 으로 종료한다.
     *
     * @param attachTypeCode 첨부 타입 코드
     * @param refId 업무 데이터의 참조 ID
     * @param updId 수정자 ID
     */
    void removeActive(String attachTypeCode, Long refId, String updId);

    /**
     * 지정된 ID 목록을 제외한 활성 첨부를 soft delete 처리한다.
     *
     * @param attachTypeCode 첨부 타입 코드
     * @param refId 업무 데이터의 참조 ID
     * @param updId 수정자 ID
     * @param excludeIds 삭제에서 제외할 첨부 ID 목록
     */
    void removeActiveExcluding(String attachTypeCode, Long refId, String updId, List<Long> excludeIds);
}
