package com.lge.winx.old.feature.measure.process;

import com.lge.winx.old.feature.measure.common.dto.MeasureDetailDto;
import com.lge.winx.old.feature.measure.process.dto.UpdateMeasureRequest;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/v1/measures")
@RequiredArgsConstructor
public class MeasureProcessController {

    private final MeasureProcessService measureProcessService;

    /**
     * Measure 정보 업데이트 (Legal Entity, Cost Center, Measure Type)
     */
    @PutMapping("/{measureId}")
    public ResponseEntity<MeasureDetailDto> updateMeasure(
            HttpServletRequest httpRequest,
            @PathVariable Long measureId,
            @RequestBody UpdateMeasureRequest request) {
        String userId = (String) httpRequest.getAttribute("userId");
        String permissionCode = (String) httpRequest.getAttribute("permissionCode");
        MeasureDetailDto updatedMeasure = measureProcessService.updateMeasure(measureId, request, userId,
                permissionCode);
        return ResponseEntity.ok(updatedMeasure);
    }

    /**
     * Module과 Measure를 함께 생성 (Unclassified 폴더 아래)
     */
    @PostMapping("/create-with-module")
    public ResponseEntity<Map<String, Long>> createMeasureWithModule(
            HttpServletRequest request,
            @RequestBody Map<String, Object> requestBody) {
        try {
            String userId = (String) request.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }

            Long rootFolderId = Long.valueOf(requestBody.get("rootFolderId").toString());
            String moduleName = (String) requestBody.get("moduleName");
            String moduleDescription = (String) requestBody.get("moduleDescription");
            String moduleLeaderId = requestBody.get("moduleLeaderId") != null
                    ? requestBody.get("moduleLeaderId").toString()
                    : null;
            String boardCoachId = requestBody.get("boardCoachId") != null ? requestBody.get("boardCoachId").toString()
                    : null;
            String pmoId = requestBody.get("pmoId") != null ? requestBody.get("pmoId").toString() : null;
            String controllerId = requestBody.get("controllerId") != null ? requestBody.get("controllerId").toString()
                    : null;

            if (moduleName == null || moduleName.trim().isEmpty()) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Module name is required");
                return ResponseEntity.badRequest().body(null);
            }

            // 담당자 필드는 선택사항으로 변경됨 (빈 값 허용)
            // Service 레어에서 null 체크 후 처리함

            Long measureId = measureProcessService.createMeasureWithModule(
                    rootFolderId,
                    moduleName.trim(),
                    moduleDescription != null ? moduleDescription.trim() : null,
                    userId,
                    moduleLeaderId != null ? moduleLeaderId.trim() : null,
                    boardCoachId != null ? boardCoachId.trim() : null,
                    pmoId != null ? pmoId.trim() : null,
                    controllerId != null ? controllerId.trim() : null);

            Map<String, Long> response = new HashMap<>();
            response.put("measureId", measureId);
            return ResponseEntity.ok(response);
        } catch (NumberFormatException e) {
            log.error("[createMeasureWithModule] Invalid rootFolderId format", e);
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Invalid rootFolderId format: " + e.getMessage());
            return ResponseEntity.badRequest().body(null);
        } catch (RuntimeException e) {
            log.error("[createMeasureWithModule] Runtime error creating measure with module: {}", e.getMessage(), e);
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage() != null ? e.getMessage() : "Runtime error occurred");
            return ResponseEntity.status(500).body(null);
        } catch (Exception e) {
            log.error("[createMeasureWithModule] Unexpected error creating measure with module", e);
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Internal server error: "
                    + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()));
            return ResponseEntity.status(500).body(null);
        }
    }

    /**
     * Excel Import를 통한 Measure 일괄 생성 (선택한 Module 하위에)
     */
    @PostMapping("/bulk-create")
    public ResponseEntity<Map<String, Object>> bulkCreateMeasures(
            HttpServletRequest request,
            @RequestBody Map<String, Object> requestBody) {
        try {
            String userId = (String) request.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }

            Object moduleIdObj = requestBody.get("moduleId");
            if (moduleIdObj == null) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "Module ID is required");
                return ResponseEntity.badRequest().body(error);
            }
            Long moduleId = Long.valueOf(moduleIdObj.toString());

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> measures = (List<Map<String, Object>>) requestBody.get("measures");
            if (measures == null || measures.isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "No measure data provided");
                return ResponseEntity.badRequest().body(error);
            }

            int count = measureProcessService.bulkCreateMeasures(moduleId, measures, userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("count", count);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("[bulkCreateMeasures] Error bulk creating measures", e);
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    /**
     * Potential 데이터 저장 (Financial Effect)
     */
    @PostMapping("/{measureId}/potential")
    public ResponseEntity<Map<String, String>> savePotential(
            HttpServletRequest httpRequest,
            @PathVariable Long measureId,
            @RequestBody com.lge.winx.old.feature.measure.process.dto.SavePotentialRequest request) {
        try {
            String userId = (String) httpRequest.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }

            request.setMeasureId(measureId);
            measureProcessService.savePotential(request, userId);

            Map<String, String> response = new HashMap<>();
            response.put("success", "true");
            response.put("message", "Potential data saved successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("[savePotential] Error saving potential data", e);
            Map<String, String> error = new HashMap<>();
            error.put("success", "false");
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    /**
     * Potential 데이터 조회 (Financial Effect)
     */
    @GetMapping("/{measureId}/potential")
    public ResponseEntity<List<com.lge.winx.old.feature.measure.process.dto.PotentialResponseDto>> getPotentials(
            HttpServletRequest httpRequest,
            @PathVariable Long measureId,
            @RequestParam Integer year) {
        try {
            String userId = (String) httpRequest.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }

            List<com.lge.winx.old.feature.measure.process.dto.PotentialResponseDto> potentials = measureProcessService.getPotentialsByMeasureIdAndYear(measureId, year);
            return ResponseEntity.ok(potentials);
        } catch (Exception e) {
            log.error("[getPotentials] Error fetching potential data", e);
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Task 목록 조회 (Measure ID로)
     */
    @GetMapping("/{measureId}/tasks")
    public ResponseEntity<List<com.lge.winx.old.feature.measure.process.dto.TaskResponseDto>> getTasks(
            HttpServletRequest httpRequest,
            @PathVariable Long measureId) {
        try {
            String userId = (String) httpRequest.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }

            List<com.lge.winx.old.feature.measure.process.dto.TaskResponseDto> tasks = measureProcessService.getTasksByMeasureId(measureId);
            return ResponseEntity.ok(tasks);
        } catch (Exception e) {
            log.error("[getTasks] Error fetching tasks", e);
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Task 생성
     */
    @PostMapping("/{measureId}/tasks")
    public ResponseEntity<com.lge.winx.old.feature.measure.process.dto.TaskResponseDto> createTask(
            HttpServletRequest httpRequest,
            @PathVariable Long measureId,
            @RequestBody com.lge.winx.old.feature.measure.process.dto.TaskRequestDto request) {
        try {
            String userId = (String) httpRequest.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }

            com.lge.winx.old.feature.measure.process.dto.TaskResponseDto task = measureProcessService.createTask(measureId, request, userId);
            return ResponseEntity.ok(task);
        } catch (Exception e) {
            log.error("[createTask] Error creating task", e);
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Task 업데이트
     */
    @PutMapping("/{measureId}/tasks/{taskId}")
    public ResponseEntity<com.lge.winx.old.feature.measure.process.dto.TaskResponseDto> updateTask(
            HttpServletRequest httpRequest,
            @PathVariable Long measureId,
            @PathVariable Long taskId,
            @RequestBody com.lge.winx.old.feature.measure.process.dto.TaskRequestDto request) {
        try {
            String userId = (String) httpRequest.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }

            com.lge.winx.old.feature.measure.process.dto.TaskResponseDto task = measureProcessService.updateTask(measureId, taskId, request);
            return ResponseEntity.ok(task);
        } catch (Exception e) {
            log.error("[updateTask] Error updating task", e);
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Task 삭제 (여러 개)
     */
    @DeleteMapping("/{measureId}/tasks")
    public ResponseEntity<Map<String, String>> deleteTasks(
            HttpServletRequest httpRequest,
            @PathVariable Long measureId,
            @RequestBody com.lge.winx.old.feature.measure.process.dto.DeleteTasksRequest request) {
        try {
            String userId = (String) httpRequest.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }

            measureProcessService.deleteTasks(measureId, request.getTaskIds());
            
            Map<String, String> response = new HashMap<>();
            response.put("success", "true");
            response.put("message", "Tasks deleted successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("[deleteTasks] Error deleting tasks", e);
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("success", "false");
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    /**
     * Potential 삭제 (여러 개)
     */
    @DeleteMapping("/{measureId}/potentials")
    public ResponseEntity<Map<String, String>> deletePotentials(
            HttpServletRequest httpRequest,
            @PathVariable Long measureId,
            @RequestBody com.lge.winx.old.feature.measure.process.dto.DeletePotentialsRequest request) {
        try {
            String userId = (String) httpRequest.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }

            measureProcessService.deletePotentials(measureId, request.getPotentialAccountIds(), request.getYear());
            
            Map<String, String> response = new HashMap<>();
            response.put("success", "true");
            response.put("message", "Potentials deleted successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("[deletePotentials] Error deleting potentials", e);
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("success", "false");
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }
}
