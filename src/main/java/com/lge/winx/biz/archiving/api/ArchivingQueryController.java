package com.lge.winx.biz.archiving.api;

import com.lge.winx.biz.archiving.api.dto.ArchivingListRequest;
import com.lge.winx.biz.archiving.api.dto.ArchivingListResponse;
import com.lge.winx.biz.archiving.application.port.ArchivingDownloadUseCase;
import com.lge.winx.biz.archiving.application.port.ArchivingListUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Archive 조회 API Controller.
 */
@Slf4j
@RestController
@RequestMapping("/v2/measure/archiving")
@RequiredArgsConstructor
@Tag(name = "V2 Measure Archiving Query", description = "Archive 목록 조회 및 엑셀 다운로드 API")
public class ArchivingQueryController {

    private final ArchivingListUseCase archivingListUseCase;
    private final ArchivingDownloadUseCase archivingDownloadUseCase;

    @Operation(
            summary = "Archive 목록 조회",
            description = "Archive 이름(keyword) 및 생성자(creator) 조건으로 필터링하고 페이징하여 목록을 반환한다.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @GetMapping
    public BaseResDto<Page<ArchivingListResponse>> getArchivingList(
            @ParameterObject @ModelAttribute ArchivingListRequest request
    ) {
        Page<ArchivingListResponse> result = archivingListUseCase.getArchivingList(request);
        return BaseResDto.success(result);
    }

    @Operation(
            summary = "Archive 엑셀 다운로드",
            description = "archivingId에 해당하는 Archive 데이터를 엑셀 파일로 다운로드한다.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    // NOTE: 현재 POI로 메모리에서 엑셀을 생성하므로 byte[] 반환으로 충분하다.
    // 추후 파일 서버(S3 등) 연동 또는 대용량 파일 스트리밍이 필요해지면
    // ResponseEntity<Resource>로 전환을 검토할 것.
    // - FileSystemResource: 디스크에서 직접 스트리밍
    // - InputStreamResource: 외부 스토리지에서 스트리밍 (메모리 절약 + 브라우저 다운로드 진행률 지원)
    @GetMapping("/{archivingId}/download")
    public ResponseEntity<byte[]> downloadArchiving(@PathVariable Long archivingId) {
        byte[] excelBytes = archivingDownloadUseCase.downloadArchiving(archivingId);

        String filename = "archiving_" + archivingId + ".xlsx";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(
                ContentDisposition.attachment().filename(filename).build());
        headers.setContentLength(excelBytes.length);

        return ResponseEntity.ok()
                .headers(headers)
                .body(excelBytes);
    }
}
