package com.lge.winx.biz.archiving.application.port;

/**
 * Archive 엑셀 다운로드 UseCase.
 */
public interface ArchivingDownloadUseCase {

    /**
     * 특정 Archive의 데이터를 엑셀 파일(byte[])로 생성하여 반환한다.
     *
     * @param archivingId 다운로드할 Archive ID
     * @return 엑셀 파일 byte 배열
     */
    byte[] downloadArchiving(Long archivingId);
}
