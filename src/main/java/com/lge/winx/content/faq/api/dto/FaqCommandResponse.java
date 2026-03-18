package com.lge.winx.content.faq.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "FAQ 등록/수정 응답")
public class FaqCommandResponse {

    @Schema(description = "FAQ ID", example = "1")
    private Long id;

    @Schema(description = "카테고리 코드", example = "C0001")
    private String faqCategoryCode;

    @Schema(description = "질문", example = "내 기본 정보를 변경하려면?")
    private String question;

    @Schema(description = "답변", example = "상단 헤더의 설정 아이콘에서 변경할 수 있습니다.")
    private String answer;

    @Schema(description = "등록일시")
    private LocalDateTime regDtm;

    @Schema(description = "수정일시", nullable = true)
    private LocalDateTime updDtm;

    public static FaqCommandResponse of(
            Long id,
            String faqCategoryCode,
            String question,
            String answer,
            LocalDateTime regDtm,
            LocalDateTime updDtm) {
        FaqCommandResponse response = new FaqCommandResponse();
        response.setId(id);
        response.setFaqCategoryCode(faqCategoryCode);
        response.setQuestion(question);
        response.setAnswer(answer);
        response.setRegDtm(regDtm);
        response.setUpdDtm(updDtm);
        return response;
    }
}
