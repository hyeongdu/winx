package com.lge.winx.attachment.application.dto;

/**
 * 서버 내부에서 생성한 파일을 첨부로 저장할 때 사용하는 커맨드다.
 *
 * <p>사용자 업로드 파일과 달리 MultipartFile 을 사용하지 않고,
 * 서버가 직접 만든 바이트 배열과 파일명을 함께 전달한다.
 *
 * <p>현재는 ARCHIVING JSON 저장 시나리오를 기준으로 사용한다.
 *
 * @param attachTypeCode 첨부 타입 코드
 * @param refId 첨부가 연결될 업무 데이터 ID
 * @param regId 등록자 ID
 * @param originalFilename 저장 시 보관할 원본 파일명
 * @param content 실제 저장할 파일 바이트
 */
public record GeneratedFileCommand(
        String attachTypeCode,
        Long refId,
        String regId,
        String originalFilename,
        byte[] content
) {
}
