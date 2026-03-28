package com.lge.winx.attachment.api.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@Schema(description = "파일 삭제 요청")
public class FileDeleteRequest {

    @NotEmpty
    @Schema(description = "삭제할 첨부파일 ID 목록")
    private List<Long> attachmentIds;
}
