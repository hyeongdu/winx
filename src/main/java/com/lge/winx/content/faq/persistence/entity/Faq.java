package com.lge.winx.content.faq.persistence.entity;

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

@Entity
@Table(name = "faq")
@Getter
@NoArgsConstructor
public class Faq {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "question", length = 500, nullable = false)
    private String question;

    @Lob
    @Column(name = "answer", nullable = false)
    private String answer;

    @Column(name = "faq_category_code", length = 50, nullable = false)
    private String faqCategoryCode;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;

    private Faq(String faqCategoryCode, String question, String answer, String regId, LocalDateTime regDtm) {
        this.faqCategoryCode = faqCategoryCode;
        this.question = question;
        this.answer = answer;
        this.regId = regId;
        this.regDtm = regDtm;
    }

    public static Faq create(String faqCategoryCode, String question, String answer, String regId, LocalDateTime regDtm) {
        return new Faq(faqCategoryCode, question, answer, regId, regDtm);
    }

    public void update(String faqCategoryCode, String question, String answer, String updId, LocalDateTime updDtm) {
        this.faqCategoryCode = faqCategoryCode;
        this.question = question;
        this.answer = answer;
        this.updId = updId;
        this.updDtm = updDtm;
    }
}
