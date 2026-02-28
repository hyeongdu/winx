package com.lge.winx.attachment.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "attachment",
    indexes = {
        @Index(name = "idx_ref_id", columnList = "ref_id"),
        @Index(name = "idx_attach_type", columnList = "attach_type_code")
    }
)
@Getter
@Setter
@NoArgsConstructor
public class Attachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "attach_type_code", length = 50, nullable = false)
    private String attachTypeCode;

    @Column(name = "ref_id", nullable = false)
    private Long refId;

    @Column(name = "name", length = 200, nullable = false)
    private String name;

    /** 첨부파일경로 (파일명 포함, UUID로 고유값 관리) */
    @Column(name = "file_path", length = 500, nullable = false, unique = true)
    private String filePath;

    @Column(name = "content", length = 500)
    private String content;

    @Column(name = "is_deleted", nullable = false)
    private Boolean isDeleted;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;

    @PrePersist
    public void prePersist() {
        if (isDeleted == null) {
            isDeleted = false;
        }
        if (regDtm == null) {
            regDtm = LocalDateTime.now();
        }
    }
}
