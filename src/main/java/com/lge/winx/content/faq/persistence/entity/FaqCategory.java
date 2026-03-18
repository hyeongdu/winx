package com.lge.winx.content.faq.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "faq_category")
@Getter
@NoArgsConstructor
public class FaqCategory {

    @Id
    @Column(name = "code", length = 50)
    private String code;

    @Column(name = "name", length = 100, nullable = false)
    private String name;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;

    private FaqCategory(String code, String name, String regId, LocalDateTime regDtm) {
        this.code = code;
        this.name = name;
        this.regId = regId;
        this.regDtm = regDtm;
    }

    public static FaqCategory create(String code, String name, String regId, LocalDateTime regDtm) {
        return new FaqCategory(code, name, regId, regDtm);
    }

    public void updateName(String name, String updId, LocalDateTime updDtm) {
        this.name = name;
        this.updId = updId;
        this.updDtm = updDtm;
    }
}
