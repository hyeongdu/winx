package com.lge.winx.old.feature.dashboard;

import com.lge.winx.old.feature.dashboard.dto.DashboardKpiDto;
import com.lge.winx.old.feature.dashboard.dto.ModulePotentialDto;
import com.lge.winx.old.feature.folder.repository.FolderRepository;
import com.lge.winx.old.feature.measure.common.repository.MeasureRepository;
import com.lge.winx.old.feature.measure.common.repository.PotentialRepository;
import com.lge.winx.old.feature.node.repository.ModuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class DashboardService {

    private final MeasureRepository measureRepository;

    private final PotentialRepository potentialRepository;

    private final ModuleRepository moduleRepository;

    private final FolderRepository folderRepository;

    /**
     * 대시보드 KPI 데이터 조회
     */
    public DashboardKpiDto getDashboardKpi(String userId, Long folderId) {
        DashboardKpiDto kpi = new DashboardKpiDto();

        // folderId가 지정된 경우, 데이터 무결성 검증: 상위 계층을 따라도 folder를 찾을 수 없는 Measure가 있는지 확인
        if (folderId != null) {
            long invalidCount = measureRepository.countByGateLevelStatusCodeWithNullFolder(1, folderId) +
                    measureRepository.countByGateLevelStatusCodeWithNullFolder(2, folderId) +
                    measureRepository.countByGateLevelStatusCodeWithNullFolder(3, folderId) +
                    measureRepository.countByGateLevelStatusCodeWithNullFolder(4, folderId);

            if (invalidCount > 0) {
                String errorMessage = String.format(
                        "데이터 무결성 오류: folderId=%d인 폴더 하위에 root_folder_id가 NULL이거나 다른 folderId를 가진 Measure가 %d개 발견되었습니다. "
                                +
                                "모든 Measure는 유효한 root_folder_id를 가져야 합니다.",
                        folderId, invalidCount);
                log.error("[getDashboardKpi] {}", errorMessage);
                // throw new IllegalStateException(errorMessage);
            }
        }

        // 1. Total Measures (GATE1~4별 통계) - 선택된 폴더 하위만
        long il1 = measureRepository.countByGateLevelStatusCode(1, folderId);
        long il2 = measureRepository.countByGateLevelStatusCode(2, folderId);
        long il3 = measureRepository.countByGateLevelStatusCode(3, folderId);
        long il4 = measureRepository.countByGateLevelStatusCode(4, folderId);

        kpi.setIl1Count(il1);
        kpi.setIl2Count(il2);
        kpi.setIl3Count(il3);
        kpi.setIl4Count(il4);
        kpi.setTotalMeasures(il1 + il2 + il3 + il4);

        // 2. My Measures (내가 생성한 Measure) - 선택된 폴더 하위만
        // folderId가 지정된 경우, 데이터 무결성 검증: 상위 계층을 따라도 folder를 찾을 수 없는 Measure가 있는지 확인
        if (folderId != null) {
            long invalidMyMeasuresCount = measureRepository.countByCreatorIdWithNullFolder(userId, folderId);
            if (invalidMyMeasuresCount > 0) {
                String errorMessage = String.format(
                        "데이터 무결성 오류: folderId=%d인 폴더 하위에 root_folder_id가 NULL이거나 다른 folderId를 가진 내 Measure가 %d개 발견되었습니다. "
                                +
                                "모든 Measure는 유효한 root_folder_id를 가져야 합니다.",
                        folderId, invalidMyMeasuresCount);
                log.error("[getDashboardKpi] {}", errorMessage);
                // throw new IllegalStateException(errorMessage);
            }
        }
        kpi.setMyMeasuresCount(measureRepository.countByCreatorId(userId, folderId));

        // 3. My Approvals (내가 올린 승인 요청) - 선택된 폴더 하위만
        // 가정: Status >= 1 이면 승인 요청됨 (0은 Draft)
        // 가정: Status 4 가 최종 승인 완료 (혹은 비즈니스 로직에 따라 다를 수 있음)
        // 승인완료 = Status 4인 내 Measure
        kpi.setMyApprovedCount(measureRepository.countByCreatorIdAndGateLevelStatusCode(userId, 4, folderId));

        // 총 승인 요청 = Status >= 1 인 내 Measure
        kpi.setMyTotalRequestCount(
                measureRepository.countByCreatorIdAndGateLevelStatusCodeGreaterThanEqual(userId, 1, folderId));

        return kpi;
    }

    /**
     * 홈페이지 KPI 데이터 조회
     * 현재는 Dashboard KPI와 동일하지만, 향후 다른 로직으로 변경 가능
     */
    public DashboardKpiDto getHomeKpi(String userId, Long folderId) {
        // 현재는 Dashboard KPI와 동일한 로직 사용
        // 향후 HomePage 전용 로직으로 변경 가능
        return getDashboardKpi(userId, folderId);
    }
    
    /**
     * Module별 Potential 정보를 월 단위로 조회
     * @param folderId Root Folder ID (필수)
     * @return Module별 Potential 집계 결과 (총액 및 월별 데이터 포함)
     * @throws IllegalArgumentException folderId가 null인 경우
     */
    public List<ModulePotentialDto> getModulePotentialByMonth(Long folderId) {
        log.info("[getModulePotentialByMonth] folderId: {}", folderId);
        
        // folderId는 필수이므로 null 체크
        if (folderId == null) {
            throw new IllegalArgumentException("folderId는 필수입니다. null일 수 없습니다.");
        }
        
        // 1. 먼저 폴더 하위의 모든 Module을 가져옴 (Potential이 없어도 포함)
        // root folder 하위의 모든 폴더 찾기 (root folder 자신도 포함)
        List<com.lge.winx.old.domain.hierarchy.Folder> foldersUnderRoot = folderRepository.findByRootFolderId(folderId);
        List<Long> folderIds = new ArrayList<>();
        // root folder 자신을 먼저 추가
        folderIds.add(folderId);
        // root folder 하위의 모든 폴더 추가
        if (foldersUnderRoot != null && !foldersUnderRoot.isEmpty()) {
            folderIds.addAll(foldersUnderRoot.stream().map(f -> f.getId()).collect(Collectors.toList()));
        }
        
        // 모든 폴더에 속한 Module 찾기
        List<com.lge.winx.old.domain.hierarchy.Module> modules = moduleRepository.findByFolderIdInAndUseYnTrue(folderIds);
        
        log.info("[getModulePotentialByMonth] Found {} modules in folder", modules.size());
        
        // 2. Module별로 DTO 초기화 (Potential이 없어도 Module은 포함)
        Map<Long, ModulePotentialDto> moduleMap = new HashMap<>();
        for (com.lge.winx.old.domain.hierarchy.Module module : modules) {
            ModulePotentialDto moduleDto = new ModulePotentialDto();
            moduleDto.setModuleId(module.getId());
            moduleDto.setModuleName(module.getName());
            moduleDto.setTotalTarget(BigDecimal.ZERO);
            moduleDto.setTotalActual(BigDecimal.ZERO);
            moduleMap.put(module.getId(), moduleDto);
        }
        
        // 3. Folder 하위의 모든 Module별, 월별 Potential 집계 조회
        // folderIds 리스트를 사용하여 모든 하위 폴더의 Potential 데이터를 포함
        // 빈 리스트인 경우 null로 변환 (쿼리에서 IS NULL 체크를 위해)
        List<Long> folderIdsParam = (folderIds == null || folderIds.isEmpty()) ? null : folderIds;
        List<Object[]> results = potentialRepository.findMonthlyPotentialByFolderIds(folderIdsParam);
        log.info("[getModulePotentialByMonth] Found {} potential records", results.size());
        
        // 4. Potential 데이터를 Module별로 그룹화
        // 새로운 구조: 각 row는 [moduleId, moduleName, year, targetAmountJan...Dec(12개), actualAmountJan...Dec(12개)]
        for (Object[] row : results) {
            if (row == null || row.length < 27) { // 3 (기본) + 12 (target) + 12 (actual) = 27
                log.warn("[getModulePotentialByMonth] Invalid row data, skipping. Expected 27 columns, got {}", 
                        row != null ? row.length : 0);
                continue;
            }
            
            Long moduleId = row[0] != null ? ((Number) row[0]).longValue() : null;
            String moduleName = row[1] != null ? (String) row[1] : null;
            Integer year = row[2] != null ? ((Number) row[2]).intValue() : null;
            
            if (moduleId == null || moduleName == null || year == null) {
                log.warn("[getModulePotentialByMonth] Missing required data, skipping row");
                continue;
            }
            
            // Module DTO 가져오기 (없으면 생성 - 혹시 모를 경우 대비)
            ModulePotentialDto moduleDto = moduleMap.get(moduleId);
            if (moduleDto == null) {
                log.warn("[getModulePotentialByMonth] Module {} not found in module list, creating new entry", moduleId);
                moduleDto = new ModulePotentialDto();
                moduleDto.setModuleId(moduleId);
                moduleDto.setModuleName(moduleName);
                moduleDto.setTotalTarget(BigDecimal.ZERO);
                moduleDto.setTotalActual(BigDecimal.ZERO);
                moduleMap.put(moduleId, moduleDto);
            }
            
            // 월별 데이터 처리 (targetAmount: row[3]~row[14], actualAmount: row[15]~row[26])
            BigDecimal[] targetAmounts = new BigDecimal[12];
            BigDecimal[] actualAmounts = new BigDecimal[12];
            BigDecimal totalTarget = BigDecimal.ZERO;
            BigDecimal totalActual = BigDecimal.ZERO;
            
            for (int month = 0; month < 12; month++) {
                // targetAmount: row[3] ~ row[14] (Jan ~ Dec)
                // Safe conversion: handle different numeric types (BigDecimal, Double, BigInteger, etc.)
                BigDecimal target = BigDecimal.ZERO;
                if (row[3 + month] != null) {
                    if (row[3 + month] instanceof BigDecimal) {
                        target = (BigDecimal) row[3 + month];
                    } else if (row[3 + month] instanceof Number) {
                        target = BigDecimal.valueOf(((Number) row[3 + month]).doubleValue());
                    } else {
                        log.warn("[getModulePotentialByMonth] Unexpected type for targetAmount at month {}: {}", 
                                month + 1, row[3 + month].getClass().getName());
                    }
                }
                targetAmounts[month] = target;
                totalTarget = totalTarget.add(target);
                
                // actualAmount: row[15] ~ row[26] (Jan ~ Dec)
                // Safe conversion: handle different numeric types (BigDecimal, Double, BigInteger, etc.)
                BigDecimal actual = BigDecimal.ZERO;
                if (row[15 + month] != null) {
                    if (row[15 + month] instanceof BigDecimal) {
                        actual = (BigDecimal) row[15 + month];
                    } else if (row[15 + month] instanceof Number) {
                        actual = BigDecimal.valueOf(((Number) row[15 + month]).doubleValue());
                    } else {
                        log.warn("[getModulePotentialByMonth] Unexpected type for actualAmount at month {}: {}", 
                                month + 1, row[15 + month].getClass().getName());
                    }
                }
                actualAmounts[month] = actual;
                totalActual = totalActual.add(actual);
                
                // 월별 데이터 추가
                ModulePotentialDto.MonthlyPotentialDto monthlyDto = new ModulePotentialDto.MonthlyPotentialDto();
                monthlyDto.setYear(year);
                monthlyDto.setMonth(month + 1); // 1-based month
                monthlyDto.setTargetAmount(target);
                monthlyDto.setActualAmount(actual);
                moduleDto.getMonthlyData().add(monthlyDto);
            }
            
            // 총액 누적
            moduleDto.setTotalTarget(moduleDto.getTotalTarget().add(totalTarget));
            moduleDto.setTotalActual(moduleDto.getTotalActual().add(totalActual));
        }
        
        // 5. Module 이름 순으로 정렬하여 반환
        List<ModulePotentialDto> resultList = new ArrayList<>(moduleMap.values());
        resultList.sort((a, b) -> {
            if (a.getModuleName() == null && b.getModuleName() == null) return 0;
            if (a.getModuleName() == null) return 1;
            if (b.getModuleName() == null) return -1;
            return a.getModuleName().compareTo(b.getModuleName());
        });
        
        log.info("[getModulePotentialByMonth] Returning {} modules", resultList.size());
        return resultList;
    }
}
