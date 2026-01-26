package com.lge.winx.old.feature.audit;

import com.lge.winx.old.feature.audit.dto.AuditLogDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/v1/audit")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogService auditLogService;

    /**
     * 특정 레코드의 변경 이력 조회
     * GET /v1/audit/records?tableName=node_measures&recordId=123
     */
    @GetMapping("/records")
    public ResponseEntity<List<AuditLogDto>> getRecordHistory(
            @RequestParam String tableName,
            @RequestParam Long recordId) {
        return ResponseEntity.ok(auditLogService.getRecordHistory(tableName, recordId));
    }

    /**
     * 특정 테이블의 변경 이력 조회 (페이징)
     * GET /v1/audit/tables/node_measures?page=0&size=20
     */
    @GetMapping("/tables/{tableName}")
    public ResponseEntity<Page<AuditLogDto>> getTableHistory(
            @PathVariable String tableName,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(auditLogService.getTableHistory(tableName, pageable));
    }

    /**
     * 특정 사용자의 변경 이력 조회 (페이징)
     * GET /v1/audit/users/{userId}?page=0&size=20
     */
    @GetMapping("/users/{userId}")
    public ResponseEntity<Page<AuditLogDto>> getUserHistory(
            @PathVariable String userId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(auditLogService.getUserHistory(userId, pageable));
    }

    /**
     * 기간별 변경 이력 조회 (페이징)
     * GET /v1/audit/date-range?startDate=2024-01-01T00:00:00&endDate=2024-12-31T23:59:59&page=0&size=20
     */
    @GetMapping("/date-range")
    public ResponseEntity<Page<AuditLogDto>> getDateRangeHistory(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(auditLogService.getDateRangeHistory(startDate, endDate, pageable));
    }

    /**
     * 특정 컬럼의 변경 이력 조회
     * GET /v1/audit/columns?tableName=node_measures&recordId=123&columnName=pmo_id
     */
    @GetMapping("/columns")
    public ResponseEntity<List<AuditLogDto>> getColumnHistory(
            @RequestParam String tableName,
            @RequestParam Long recordId,
            @RequestParam String columnName) {
        return ResponseEntity.ok(auditLogService.getColumnHistory(tableName, recordId, columnName));
    }

    /**
     * 모든 audit log 삭제
     * DELETE /v1/audit/all
     */
    @DeleteMapping("/all")
    public ResponseEntity<Void> deleteAll() {
        auditLogService.deleteAll();
        return ResponseEntity.ok().build();
    }
}

