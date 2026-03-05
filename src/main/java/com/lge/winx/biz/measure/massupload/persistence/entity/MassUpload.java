package com.lge.winx.biz.measure.massupload.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mass Upload 응답 이력.
 * <p>업로드 처리 후 결과 JSON을 저장한다. file_name은 클라이언트 파일명 + 요청 시각으로 중복을 피한다.</p>
 */
@Entity
@Table(name = "mass_upload")
@Getter
@Setter
@NoArgsConstructor
public class MassUpload {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "node_business_id", nullable = false)
    private Long nodeBusinessId;

    @Column(name = "file_name", nullable = false, length = 500)
    private String fileName;

    @Lob
    @Column(name = "response", nullable = false, columnDefinition = "LONGTEXT")
    private String response;

    @Column(name = "reg_id", nullable = false, length = 255)
    private String regId = "SYSTEM";

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;

    public static MassUpload of(Long nodeBusinessId, String fileName, String responseJson, String regId, LocalDateTime regDtm) {
        MassUpload entity = new MassUpload();
        entity.setNodeBusinessId(nodeBusinessId);
        entity.setFileName(fileName);
        entity.setResponse(responseJson);
        entity.setRegId(regId != null ? regId : "SYSTEM");
        entity.setRegDtm(regDtm);
        return entity;
    }
}
