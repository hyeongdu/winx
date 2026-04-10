package com.lge.winx.biz.archiving.api;

import com.lge.winx.biz.archiving.api.dto.ArchivingCreateResponse;
import com.lge.winx.biz.archiving.api.dto.CreateArchivingRequest;
import com.lge.winx.biz.archiving.application.port.ArchivingCreateUseCase;
import com.lge.winx.biz.archiving.application.port.ArchivingDeleteUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Archive 생성 API Controller.
 */
@Slf4j
@RestController
@RequestMapping("/v2/measure/archiving")
@RequiredArgsConstructor
@Tag(name = "V2 Measure Archiving Command", description = "Archive 생성 API")
public class ArchivingCommandController {

    private final ArchivingCreateUseCase archivingCreateUseCase;
    private final ArchivingDeleteUseCase archivingDeleteUseCase;

    @Operation(
            summary = "Archive 생성",
            description = "Archive 이름을 입력받아 새로운 Archive를 생성한다.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @PostMapping
    public BaseResDto<ArchivingCreateResponse> createArchiving(
            @Valid @RequestBody CreateArchivingRequest request
    ) {
        ArchivingCreateResponse response = archivingCreateUseCase.createArchiving(request);
        return BaseResDto.success(response);
    }

    @Operation(
            summary = "Archive 삭제",
            description = "archivingId에 해당하는 Archive와 연관 첨부파일을 삭제한다.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @DeleteMapping("/{archivingId}")
    public BaseResDto<Void> deleteArchiving(@PathVariable Long archivingId) {
        archivingDeleteUseCase.deleteArchiving(archivingId);
        return BaseResDto.success(null);
    }
}
