package com.lge.winx.old.feature.dashboard;

import com.lge.winx.old.feature.dashboard.dto.DashboardKpiDto;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/v1/measures")
@RequiredArgsConstructor
public class DashboardController {
    
    private DashboardService dashboardService;

    /**
     * 대시보드 KPI 데이터 조회
     */
    @GetMapping("/dashboard/kpi")
    public ResponseEntity<?> getDashboardKpi(
            HttpServletRequest request,
            @RequestParam(required = false) Long folderId) {
        try {
            String userId = (String) request.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }
            DashboardKpiDto kpi = dashboardService.getDashboardKpi(userId, folderId);
            return ResponseEntity.ok(kpi);
        } catch (IllegalStateException e) {
            log.error("[getDashboardKpi] Data integrity error: {}", e.getMessage());
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        } catch (Exception e) {
            log.error("[getDashboardKpi] Unexpected error: {}", e.getMessage(), e);
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Dashboard KPI 데이터를 불러오는데 실패했습니다: " + e.getMessage());
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    /**
     * 홈페이지 KPI 데이터 조회
     */
    @GetMapping("/home/kpi")
    public ResponseEntity<?> getHomeKpi(
            HttpServletRequest request,
            @RequestParam(required = false) Long folderId) {
        try {
            String userId = (String) request.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }
            DashboardKpiDto kpi = dashboardService.getHomeKpi(userId, folderId);
            return ResponseEntity.ok(kpi);
        } catch (IllegalStateException e) {
            log.error("[getHomeKpi] Data integrity error: {}", e.getMessage());
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        } catch (Exception e) {
            log.error("[getHomeKpi] Unexpected error: {}", e.getMessage(), e);
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Home KPI 데이터를 불러오는데 실패했습니다: " + e.getMessage());
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }
    
    /**
     * Module별 Potential 정보를 월 단위로 조회
     */
    @GetMapping("/dashboard/module-potential")
    public ResponseEntity<?> getModulePotential(
            HttpServletRequest request,
            @RequestParam(required = true) Long folderId) {
        try {
            String userId = (String) request.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }
            log.info("[getModulePotential] Calling getModulePotentialByMonth with folderId: {}", folderId);
            List<com.lge.winx.old.feature.dashboard.dto.ModulePotentialDto> modulePotential =
                dashboardService.getModulePotentialByMonth(folderId);
            log.info("[getModulePotential] Returned {} modules", modulePotential != null ? modulePotential.size() : 0);
            return ResponseEntity.ok(modulePotential);
        } catch (Exception e) {
            log.error("[getModulePotential] Unexpected error: {}", e.getMessage(), e);
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Module Potential 데이터를 불러오는데 실패했습니다: " + e.getMessage());
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }
}
