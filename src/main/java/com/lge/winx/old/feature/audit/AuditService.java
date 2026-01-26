package com.lge.winx.old.feature.audit;

import com.lge.winx.old.domain.audit.AuditLog;
import com.lge.winx.old.feature.audit.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    private final TableColumnDescriptionUtil descriptionUtil;

    // ThreadLocal을 사용하여 현재 스레드에서 audit 로깅 비활성화 플래그 관리
    private static final ThreadLocal<Boolean> SKIP_AUDIT = ThreadLocal.withInitial(() -> false);

    /**
     * 현재 스레드에서 audit 로깅 비활성화
     */
    public static void skipAudit() {
        SKIP_AUDIT.set(true);
    }

    /**
     * 현재 스레드에서 audit 로깅 활성화 (기본값)
     */
    public static void enableAudit() {
        SKIP_AUDIT.set(false);
    }

    /**
     * 현재 스레드에서 audit 로깅이 비활성화되어 있는지 확인
     */
    public static boolean isAuditSkipped() {
        return SKIP_AUDIT.get();
    }

    /**
     * ThreadLocal 정리 (메모리 누수 방지)
     */
    public static void clearSkipFlag() {
        SKIP_AUDIT.remove();
    }

    /**
     * 단일 컬럼 변경 이력 저장
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, transactionManager = "@Transactional(propagation = Propagation.REQUIRES_NEW)Manager")
    public void logChange(String tableName, Long recordId, String columnName,
                         Object oldValue, Object newValue, String operationType,
                         String changedBy) {

        // Test 메뉴를 통한 작업은 audit 로그를 남기지 않음
        if (isAuditSkipped()) {
            return;
        }

        // 승인 관련 테이블은 audit 로그를 저장하지 않음
        if ("gate_requests".equals(tableName) || "gate_approvers".equals(tableName)) {
            return;
        }

        // 값이 동일하면 로그 저장하지 않음
        if (oldValue == null && newValue == null) {
            return;
        }
        if (oldValue != null && newValue != null) {
            // BigDecimal의 경우 scale(소수점 자릿수) 차이를 무시하고 비교
            if (oldValue instanceof java.math.BigDecimal && newValue instanceof java.math.BigDecimal) {
                if (((java.math.BigDecimal) oldValue).compareTo((java.math.BigDecimal) newValue) == 0) {
                    return;
                }
            } else if (oldValue.equals(newValue)) {
                return;
            }
        }

        AuditLog log = new AuditLog();
        log.setTableName(tableName);
        log.setTableDescription(descriptionUtil.getTableDescription(tableName));
        log.setRecordId(recordId);
        log.setColumnName(columnName);
        log.setColumnDescription(descriptionUtil.getColumnDescription(tableName, columnName));
        log.setOldValue(oldValue != null ? oldValue.toString() : null);
        log.setNewValue(newValue != null ? newValue.toString() : null);
        log.setOperationType(operationType);
        log.setChangedBy(changedBy);
        log.setChangedAt(LocalDateTime.now());

        // HTTP 요청 정보 저장 (있는 경우)
        HttpServletRequest request = getCurrentRequest();
        if (request != null) {
            log.setIpAddress(getClientIpAddress(request));
            log.setUserAgent(request.getHeader("User-Agent"));
        }

        auditLogRepository.save(log);
    }

    /**
     * 여러 컬럼 변경 이력 일괄 저장
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, transactionManager = "@Transactional(propagation = Propagation.REQUIRES_NEW)Manager")
    public void logChanges(String tableName, Long recordId,
                          List<ColumnChange> changes, String operationType,
                          String changedBy) {

        // Test 메뉴를 통한 작업은 audit 로그를 남기지 않음
        if (isAuditSkipped()) {
            return;
        }

        // 승인 관련 테이블은 audit 로그를 저장하지 않음
        if ("gate_requests".equals(tableName) || "gate_approvers".equals(tableName)) {
            return;
        }

        for (ColumnChange change : changes) {
            logChange(tableName, recordId, change.getColumnName(),
                     change.getOldValue(), change.getNewValue(),
                     operationType, changedBy);
        }
    }

    /**
     * 현재 HTTP 요청 가져오기
     */
    private HttpServletRequest getCurrentRequest() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder
                    .getRequestAttributes();
            if (attributes != null) {
                return attributes.getRequest();
            }
        } catch (Exception e) {
            // RequestContextHolder가 없는 경우 (비동기 작업 등) 무시
        }
        return null;
    }

    /**
     * 클라이언트 IP 주소 추출
     */
    private String getClientIpAddress(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        
        // X-Forwarded-For에 여러 IP가 있는 경우 첫 번째 IP 사용
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        
        return ip;
    }

    /**
     * 컬럼 변경 정보를 담는 내부 클래스
     */
    public static class ColumnChange {
        private String columnName;
        private Object oldValue;
        private Object newValue;

        public ColumnChange(String columnName, Object oldValue, Object newValue) {
            this.columnName = columnName;
            this.oldValue = oldValue;
            this.newValue = newValue;
        }

        // Getters
        public String getColumnName() {
            return columnName;
        }

        public Object getOldValue() {
            return oldValue;
        }

        public Object getNewValue() {
            return newValue;
        }
    }
}

