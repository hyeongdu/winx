package com.lge.winx.biz.archiving.application.port;

/**
 * Archive 삭제 UseCase.
 */
public interface ArchivingDeleteUseCase {

    /**
     * archivingId에 해당하는 Archive와 연관 첨부파일을 삭제한다.
     *
     * @param archivingId 삭제할 Archive ID
     */
    void deleteArchiving(Long archivingId);
}
