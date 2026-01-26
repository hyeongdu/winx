package com.lge.winx.old.feature.measure.list;

import com.lge.winx.old.domain.common.CommonMeasureStatus;

import com.lge.winx.old.feature.measure.common.dto.MeasureDetailDto;
import com.lge.winx.old.feature.measure.common.dto.MeasureTypeDto;

import com.lge.winx.old.feature.commoncode.repository.CommonMeasureStatusRepository;

import com.lge.winx.old.feature.measure.list.dto.MeasureListDto;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/v1/measures")
@RequiredArgsConstructor
public class MeasureListController {

    private final MeasureListService measureListService;

    private final CommonMeasureStatusRepository commonMeasureStatusRepository;

    /**
     * Measure 상세 정보 조회
     */
    @GetMapping("/{measureId}")
    public ResponseEntity<?> getMeasureDetail(@PathVariable Long measureId) {
        try {
            log.info("[getMeasureDetail] Request received for measureId: {}", measureId);
            MeasureDetailDto measureDetail = measureListService.getMeasureDetail(measureId);
            log.info("[getMeasureDetail] Successfully loaded measure detail for ID: {}", measureId);
            return ResponseEntity.ok(measureDetail);
        } catch (RuntimeException e) {
            log.error("[getMeasureDetail] Error loading measure detail for ID: {}", measureId, e);
            e.printStackTrace();
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            errorResponse.put("message", "Measure 상세 정보를 불러오는데 실패했습니다: " + e.getMessage());
            // Measure not found 또는 not active인 경우 404 반환
            if (e.getMessage() != null
                    && (e.getMessage().contains("not found") || e.getMessage().contains("not active"))) {
                return ResponseEntity.status(404).body(errorResponse);
            }
            return ResponseEntity.status(500).body(errorResponse);
        } catch (Exception e) {
            log.error("[getMeasureDetail] Unexpected error loading measure detail for ID: {}", measureId, e);
            e.printStackTrace();
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Internal server error");
            errorResponse.put("message", "Measure 상세 정보를 불러오는 중 예상치 못한 오류가 발생했습니다: " + e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    /**
     * 사용 가능한 모든 Measure Type 목록 조회
     */
    @GetMapping("/types")
    public ResponseEntity<List<MeasureTypeDto>> getAllMeasureTypes() {
        List<MeasureTypeDto> types = measureListService.getAllMeasureTypes();
        return ResponseEntity.ok(types);
    }

    /**
     * Measure Status 목록 조회 (status_code 오름차순)
     */
    @GetMapping("/statuses")
    public ResponseEntity<List<CommonMeasureStatus>> getMeasureStatuses() {
        List<CommonMeasureStatus> statuses = commonMeasureStatusRepository.findAll()
                .stream()
                .sorted(Comparator.comparing(CommonMeasureStatus::getStatusCode))
                .collect(Collectors.toList());
        return ResponseEntity.ok(statuses);
    }

    /**
     * 모든 Measures 목록 조회 (필터링 지원) - 최적화 버전
     * 하위 호환성을 위해 유지 (페이징 없이 전체 조회)
     */
    @GetMapping("/list")
    public ResponseEntity<List<MeasureListDto>> getAllMeasures(
            @RequestParam(required = false) Long moduleId,
            @RequestParam(required = false) Long workstreamId,
            @RequestParam(required = false) Long folderId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String searchKeyword,
            @RequestParam(required = false) String measureOwner) {
        try {
            java.time.LocalDateTime start = null;
            java.time.LocalDateTime end = null;

            if (startDate != null && !startDate.trim().isEmpty()) {
                try {
                    // 날짜 형식 검증: yyyy-MM-dd 형식인지 확인
                    if (startDate.matches("\\d{4}-\\d{2}-\\d{2}")) {
                        start = java.time.LocalDateTime.parse(startDate + "T00:00:00");
                    } else {
                        log.warn("[getAllMeasures] Invalid startDate format: {}", startDate);
                    }
                } catch (Exception e) {
                    log.warn("[getAllMeasures] Failed to parse startDate: {}", startDate, e);
                }
            }
            if (endDate != null && !endDate.trim().isEmpty()) {
                try {
                    // 날짜 형식 검증: yyyy-MM-dd 형식인지 확인
                    if (endDate.matches("\\d{4}-\\d{2}-\\d{2}")) {
                        end = java.time.LocalDateTime.parse(endDate + "T23:59:59");
                    } else {
                        log.warn("[getAllMeasures] Invalid endDate format: {}", endDate);
                    }
                } catch (Exception e) {
                    log.warn("[getAllMeasures] Failed to parse endDate: {}", endDate, e);
                }
            }

            List<MeasureListDto> measures = measureListService.getAllMeasures(
                    moduleId, workstreamId, folderId, start, end, searchKeyword, measureOwner);
            return ResponseEntity.ok(measures);
        } catch (Exception e) {
            log.error("[getAllMeasures] Error loading measures list", e);
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * 모든 Measures 목록 조회 (페이징 지원) - 최적화 버전
     */
    @GetMapping("/list/page")
    public ResponseEntity<Page<MeasureListDto>> getAllMeasuresPage(
            HttpServletRequest request,
            @RequestParam(required = false) Long moduleId,
            @RequestParam(required = false) Long workstreamId,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) Long initiativeId,
            @RequestParam(required = false) Long folderId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String searchKeyword,
            @RequestParam(required = false) String measureOwner,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            String userId = (String) request.getAttribute("userId");
            String permissionCode = (String) request.getAttribute("permissionCode");

            if (userId == null) {
                return ResponseEntity.status(401).build();
            }

            java.time.LocalDateTime start = null;
            java.time.LocalDateTime end = null;

            if (startDate != null && !startDate.trim().isEmpty()) {
                try {
                    // 날짜 형식 검증: yyyy-MM-dd 형식인지 확인
                    if (startDate.matches("\\d{4}-\\d{2}-\\d{2}")) {
                        start = java.time.LocalDateTime.parse(startDate + "T00:00:00");
                    } else {
                        log.warn("[getAllMeasuresPage] Invalid startDate format: {}", startDate);
                    }
                } catch (Exception e) {
                    log.warn("[getAllMeasuresPage] Failed to parse startDate: {}", startDate, e);
                }
            }
            if (endDate != null && !endDate.trim().isEmpty()) {
                try {
                    // 날짜 형식 검증: yyyy-MM-dd 형식인지 확인
                    if (endDate.matches("\\d{4}-\\d{2}-\\d{2}")) {
                        end = java.time.LocalDateTime.parse(endDate + "T23:59:59");
                    } else {
                        log.warn("[getAllMeasuresPage] Invalid endDate format: {}", endDate);
                    }
                } catch (Exception e) {
                    log.warn("[getAllMeasuresPage] Failed to parse endDate: {}", endDate, e);
                }
            }

            // ADMIN 권한 체크 (PMO도 전체 조회 가능하도록 추가)
            boolean isAdmin = permissionCode != null && ("ADMIN".equalsIgnoreCase(permissionCode) ||
                    "ADM".equalsIgnoreCase(permissionCode) || "PMO".equalsIgnoreCase(permissionCode))
                    || (userId != null && "admin".equalsIgnoreCase(userId));

            log.info("[getAllMeasuresPage] userId: {}, permissionCode: {}, isAdmin: {}, measureOwner param: {}",
                    userId, permissionCode, isAdmin, measureOwner);

            String finalMeasureOwner = measureOwner;
            String finalUserId = isAdmin ? null : userId;

            log.info(
                    "[getAllMeasuresPage] isAdmin: {}, userId: {}, finalUserId: {}, measureOwner param: {}, finalMeasureOwner: {}",
                    isAdmin, userId, finalUserId, measureOwner, finalMeasureOwner);

            Pageable pageable = PageRequest.of(page, size, Sort.by("registeredDate").descending());
            Page<MeasureListDto> measures = measureListService.getAllMeasuresPage(
                    moduleId, workstreamId, projectId, initiativeId, folderId, start, end, searchKeyword,
                    finalMeasureOwner, finalUserId,
                    isAdmin, pageable);

            log.info("[getAllMeasuresPage] Returned {} measures (total: {})",
                    measures.getContent().size(), measures.getTotalElements());

            return ResponseEntity.ok(measures);
        } catch (Exception e) {
            log.error("[getAllMeasuresPage] Error loading measures list", e);
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * Measure Owner 목록 조회 (중복 제거)
     * folderId를 사용하여 root_folder_id 기반 필터링으로 성능 최적화
     */
    @GetMapping("/list/owners")
    public ResponseEntity<List<String>> getMeasureOwners(
            @RequestParam(required = false) Long moduleId,
            @RequestParam(required = false) Long workstreamId,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) Long initiativeId,
            @RequestParam(required = false) Long folderId) {
        try {
            List<String> owners = measureListService.getDistinctMeasureOwners(moduleId, workstreamId, projectId,
                    initiativeId, folderId);
            return ResponseEntity.ok(owners);
        } catch (Exception e) {
            log.error("[getMeasureOwners] Error loading measure owners", e);
            return ResponseEntity.status(500).build();
        }
    }
}
