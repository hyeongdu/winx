package com.lge.winx.biz.syslog.persistence.repository.query;

import com.lge.winx.biz.syslog.application.dto.SystemLogListFilter;
import com.lge.winx.biz.syslog.persistence.entity.SystemLog;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
public class SystemLogListQueryRepositoryImpl implements SystemLogListQueryRepository {

    @PersistenceContext
    private EntityManager entityManager;

    private static final String BASE_FROM = " from SystemLog sl " +
            " left join NodeMeasure nm on nm.id = sl.nodeMeasureId ";
    private static final String BASE_WHERE = " where (sl.nodeBusinessId = :nodeBusinessId or sl.nodeBusinessId is null) " +
            " and (:userId is null or sl.regId = :userId) " +
            " and (:measureTrackingId is null or nm.trackingId like :measureTrackingIdPattern) " +
            " and (:measureName is null or nm.name like :measureNamePattern) " +
            " and (:systemLogMenuTypeCode is null or sl.systemLogMenuTypeCode = :systemLogMenuTypeCode) " +
            " and (:systemLogActionTypeCode is null or sl.systemLogActionTypeCode = :systemLogActionTypeCode) " +
            " and (:regDtmStart is null or sl.regDtm >= :regDtmStart) " +
            " and (:regDtmEnd is null or sl.regDtm <= :regDtmEnd) ";

    @Override
    public Page<SystemLog> findAll(SystemLogListFilter filter, Pageable pageable, String lang) {
        if (filter == null || filter.getNodeBusinessId() == null) {
            return new PageImpl<>(List.of(), pageable, 0L);
        }
        String measureTrackingIdPattern = toLikePattern(filter.getMeasureTrackingId());
        String measureNamePattern = toLikePattern(filter.getMeasureName());

        String orderBy = buildOrderBy(pageable, lang);
        List<SystemLog> content = entityManager.createQuery(
                        "select sl" + BASE_FROM + BASE_WHERE + orderBy, SystemLog.class)
                .setParameter("nodeBusinessId", filter.getNodeBusinessId())
                .setParameter("userId", filter.getUserId())
                .setParameter("measureTrackingId", filter.getMeasureTrackingId())
                .setParameter("measureTrackingIdPattern", measureTrackingIdPattern)
                .setParameter("measureName", filter.getMeasureName())
                .setParameter("measureNamePattern", measureNamePattern)
                .setParameter("systemLogMenuTypeCode", filter.getSystemLogMenuTypeCode())
                .setParameter("systemLogActionTypeCode", filter.getSystemLogActionTypeCode())
                .setParameter("regDtmStart", filter.getRegDtmStart())
                .setParameter("regDtmEnd", filter.getRegDtmEnd())
                .setFirstResult((int) pageable.getOffset())
                .setMaxResults(pageable.getPageSize())
                .getResultList();

        Long total = entityManager.createQuery(
                        "select count(sl.id)" + BASE_FROM + BASE_WHERE, Long.class)
                .setParameter("nodeBusinessId", filter.getNodeBusinessId())
                .setParameter("userId", filter.getUserId())
                .setParameter("measureTrackingId", filter.getMeasureTrackingId())
                .setParameter("measureTrackingIdPattern", measureTrackingIdPattern)
                .setParameter("measureName", filter.getMeasureName())
                .setParameter("measureNamePattern", measureNamePattern)
                .setParameter("systemLogMenuTypeCode", filter.getSystemLogMenuTypeCode())
                .setParameter("systemLogActionTypeCode", filter.getSystemLogActionTypeCode())
                .setParameter("regDtmStart", filter.getRegDtmStart())
                .setParameter("regDtmEnd", filter.getRegDtmEnd())
                .getSingleResult();

        return new PageImpl<>(content, pageable, total == null ? 0L : total);
    }

    @Override
    public List<SystemLog> findAllForExport(SystemLogListFilter filter) {
        if (filter == null || filter.getNodeBusinessId() == null) {
            return List.of();
        }
        String measureTrackingIdPattern = toLikePattern(filter.getMeasureTrackingId());
        String measureNamePattern = toLikePattern(filter.getMeasureName());
        return entityManager.createQuery(
                        "select sl" + BASE_FROM + BASE_WHERE + " order by sl.regDtm desc ", SystemLog.class)
                .setParameter("nodeBusinessId", filter.getNodeBusinessId())
                .setParameter("userId", filter.getUserId())
                .setParameter("measureTrackingId", filter.getMeasureTrackingId())
                .setParameter("measureTrackingIdPattern", measureTrackingIdPattern)
                .setParameter("measureName", filter.getMeasureName())
                .setParameter("measureNamePattern", measureNamePattern)
                .setParameter("systemLogMenuTypeCode", filter.getSystemLogMenuTypeCode())
                .setParameter("systemLogActionTypeCode", filter.getSystemLogActionTypeCode())
                .setParameter("regDtmStart", filter.getRegDtmStart())
                .setParameter("regDtmEnd", filter.getRegDtmEnd())
                .getResultList();
    }

    private static String toLikePattern(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return "%" + value.trim() + "%";
    }

    private String buildOrderBy(Pageable pageable, String lang) {
        if (pageable.getSort().isUnsorted()) {
            return " order by sl.regDtm desc ";
        }
        String orderBy = pageable.getSort().stream()
                .map(order -> toOrderExpression(order, lang))
                .filter(expr -> expr != null && !expr.isBlank())
                .collect(Collectors.joining(", "));
        if (orderBy.isBlank()) {
            return " order by sl.regDtm desc ";
        }
        return " order by " + orderBy + " ";
    }

    private String toOrderExpression(Sort.Order order, String lang) {
        String direction = order.getDirection().name().toLowerCase();
        String property = order.getProperty();
        if ("regDtm".equals(property)) {
            return "sl.regDtm " + direction;
        }
        if ("measureTrackingId".equals(property) || "nodeMeasureTrackingId".equals(property)) {
            return "nm.trackingId " + direction;
        }
        if ("measureName".equals(property) || "nodeMeasureName".equals(property)) {
            return "nm.name " + direction;
        }
        if ("logDetail".equals(property)) {
            return resolveLogDetailOrderExpression(lang) + " " + direction;
        }
        return null;
    }

    private String resolveLogDetailOrderExpression(String lang) {
        boolean useEn = lang != null && lang.trim().toLowerCase().startsWith("en");
        if (useEn) {
            return "coalesce(nullif(sl.logDetailEn, ''), sl.logDetail)";
        }
        return "coalesce(nullif(sl.logDetail, ''), sl.logDetailEn)";
    }
}
