package com.lge.winx.account.access.api;

import com.lge.winx.common.enums.ExcelUploadTemplate;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "V2 User Information Template", description = "User Information 엑셀 양식 다운로드 API")
@RestController
@RequestMapping("/v2/account-access/user-authorities")
public class UserAuthorityTemplateQueryController {

    @Operation(
            summary = "User Information 등록 엑셀 양식 다운로드",
            description = "사업/범사업 공통 User Information 등록용 엑셀 양식을 파일로 다운로드합니다.")
    @GetMapping("/template")
    public ResponseEntity<Resource> downloadUserInformationTemplate() {
        ExcelUploadTemplate template = ExcelUploadTemplate.USER_INFORMATION;
        Resource resource = new ClassPathResource(template.classpathPath());

        ContentDisposition contentDisposition = ContentDisposition.attachment()
                .filename(template.getFileName())
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition.toString())
                .contentType(MediaType.parseMediaType(ExcelUploadTemplate.XLSX_MEDIA_TYPE))
                .body(resource);
    }
}
