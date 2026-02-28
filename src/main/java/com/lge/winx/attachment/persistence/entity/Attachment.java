package com.lge.winx.attachment.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 시스템 관리 첨부파일
 */
@Entity
@Table(
    name = "attachment"
)
@Getter
@Setter
@NoArgsConstructor
public class Attachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    /** 첨부파일구분코드 (com_code.group_code='attachment_type_code' 참조) */
    @Column(name = "attach_type_code", nullable = false, length = 50)
    private String attachTypeCode;

    /** 참조 테이블의 일련번호 */
    @Column(name = "ref_id", nullable = false)
    private Long refId;

    /** 첨부파일이름 */
    @Column(name = "name", nullable = false, length = 200)
    private String name;

    /** 첨부파일경로 (파일명 포함, UUID로 고유값 관리) */
    @Column(name = "file_path", nullable = false, length = 500, unique = true)
    private String filePath;

    /** 내용 */
    @Column(name = "content", length = 500)
    private String content;

    /** 삭제유무(TRUE:1 / FALSE:0) */
    @Column(name = "is_deleted", nullable = false)
    private Boolean isDeleted = false;

    /** 등록자 ID */
    @Column(name = "reg_id", nullable = false, length = 255)
    private String regId = "SYSTEM";

    /** 등록일시 */
    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;

    /** 수정자 ID */
    @Column(name = "upd_id", length = 255)
    private String updId;

    /** 수정일시 */
    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;
}
