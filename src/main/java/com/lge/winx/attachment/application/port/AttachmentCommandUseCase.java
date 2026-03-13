package com.lge.winx.attachment.application.port;

import com.lge.winx.attachment.application.dto.AttachmentMetadataDto;
import com.lge.winx.attachment.application.dto.AttachmentSaveCommand;
import org.springframework.web.multipart.MultipartFile;

/**
 * 첨부파일 저장/교체 명령용 유스케이스.
 */
public interface AttachmentCommandUseCase {

    /**
     * 새로운 첨부파일을 저장한다.
     * 기존 활성 첨부는 건드리지 않으므로, "최초 등록" 시나리오에서 사용한다.
     *
     * 사용 예:
     * - 사업 생성 시 사업 카드 이미지 최초 저장
     *
     * @param command 첨부 유형, 참조 ID, 등록자 ID
     * @param file 업로드 파일
     * @return 저장된 첨부 메타데이터
     */
    AttachmentMetadataDto saveNew(AttachmentSaveCommand command, MultipartFile file);

    /**
     * 현재 활성 첨부파일을 새 파일로 교체한다.
     * 새 첨부 저장이 끝난 뒤 기존 활성 첨부를 soft delete 처리한다.
     *
     * 사용 예:
     * - 사업 카드 배경 이미지 변경
     *
     * @param command 첨부 유형, 참조 ID, 등록자 ID
     * @param file 업로드 파일
     * @return 저장된 새 첨부 메타데이터
     */
    AttachmentMetadataDto replaceActive(AttachmentSaveCommand command, MultipartFile file);
}
