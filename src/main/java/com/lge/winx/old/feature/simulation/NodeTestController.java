package com.lge.winx.old.feature.simulation;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/v1/admin/node-test")
@RequiredArgsConstructor
public class NodeTestController {

    private NodeTestService nodeTestService;

    @PostMapping
    public ResponseEntity<?> createTestNodes(HttpServletRequest request,
            @RequestParam Long folderId,
            @RequestParam(defaultValue = "10") Integer count) {
        try {
            // 1. Permission Check (Must be ADMIN)
            String userId = (String) request.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }

            // Measure 개수 검증 (최대 10000개)
            if (count == null || count <= 0) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Measure 개수는 1개 이상이어야 합니다.");
                return ResponseEntity.status(400).body(errorResponse);
            }
            if (count > 10000) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Measure 개수는 최대 10000개까지 입력 가능합니다.");
                return ResponseEntity.status(400).body(errorResponse);
            }

            log.info("Executing NodeTest for user: {} under folder: {} with count: {}", userId, folderId, count);

            nodeTestService.createRandomTestMeasures(userId, folderId, count);

            Map<String, String> response = new HashMap<>();
            response.put("message", count + " Random Test Measures Created Successfully");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Failed to create test nodes", e);
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    /**
     * NodeCreateTest: root folder 밑에 계층 구조를 생성하고 measure를 지정된 개수만큼 생성
     * Module > Workstream > Project(옵션) > Measure
     */
    @PostMapping("/node-create-test")
    public ResponseEntity<?> createNodeHierarchyWithMeasures(HttpServletRequest request,
            @RequestParam Long folderId,
            @RequestParam Integer moduleNumber,
            @RequestParam Boolean includeProject,
            @RequestParam Integer measureCount) {
        try {
            String userId = (String) request.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }

            // Measure 개수 검증 (최대 10000개)
            if (measureCount == null || measureCount <= 0) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Measure 개수는 1개 이상이어야 합니다.");
                return ResponseEntity.status(400).body(errorResponse);
            }
            if (measureCount > 10000) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Measure 개수는 최대 10000개까지 입력 가능합니다.");
                return ResponseEntity.status(400).body(errorResponse);
            }

            log.info("Executing NodeCreateTest for user: {} under folder: {} with moduleNumber: {}, includeProject: {} and measure count: {}", 
                    userId, folderId, moduleNumber, includeProject, measureCount);

            nodeTestService.createNodeHierarchyWithMeasures(userId, folderId, moduleNumber, includeProject, measureCount);

            Map<String, String> response = new HashMap<>();
            response.put("message", "Node hierarchy with " + measureCount + " measures created successfully");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Failed to create node hierarchy with measures", e);
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }
}
