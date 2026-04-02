package com.lge.winx.biz.syslog.persistence.repository.query;

import com.lge.winx.biz.syslog.application.dto.SystemLogListFilter;
import com.lge.winx.biz.syslog.persistence.entity.SystemLog;
import com.lge.winx.common.enums.ComCodeGroup;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

/**
 * 시스템 로그 목록 JPQL.
 * <p>{@link com.lge.winx.account.user.persistence.entity.User} 는 조인하지 않는다(inner/left 모두 사용 안 함).
 * 등록자·Owner 이름 검색은 애플리케이션에서 ID 목록만 조회한 뒤 {@code reg_id}·{@code measure_owner_id} IN 으로 처리한다.</p>
 */
@Repository
public class SystemLogListQueryRepositoryImpl implements SystemLogListQueryRepository {

    @PersistenceContext
    private EntityManager entityManager;

    private static final String BASE_FROM = " from SystemLog sl " +
            " left join NodeMeasure nm on nm.id = sl.nodeMeasureId " +
            " left join ComCode menuCc on menuCc.groupCode = '" + ComCodeGroup.SYSTEM_LOG_MENU_TYPE_CODE.getGroupCode() + "' "
            + "and menuCc.code = sl.systemLogMenuTypeCode " +
            " left join ComCode actionCc on actionCc.groupCode = '" + ComCodeGroup.SYSTEM_LOG_ACTION_TYPE_CODE.getGroupCode() + "' "
            + "and actionCc.code = sl.systemLogActionTypeCode ";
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

        String whereClause = buildWhereClause(filter);
        String orderBy = buildOrderBy(pageable, lang);
        Map<String, Object> params = buildBaseParams(filter, measureTrackingIdPattern, measureNamePattern);
        addKeywordParams(filter, params);

        TypedQuery<SystemLog> dataQuery =
                entityManager.createQuery("select sl" + BASE_FROM + whereClause + orderBy, SystemLog.class);
        bindParams(dataQuery, params);
        List<SystemLog> content = dataQuery
                .setFirstResult((int) pageable.getOffset())
                .setMaxResults(pageable.getPageSize())
                .getResultList();

        TypedQuery<Long> countQuery = entityManager.createQuery("select count(sl.id)" + BASE_FROM + whereClause, Long.class);
        bindParams(countQuery, params);
        Long total = countQuery.getSingleResult();

        return new PageImpl<>(content, pageable, total == null ? 0L : total);
    }

    @Override
    public List<SystemLog> findAllForExport(SystemLogListFilter filter) {
        if (filter == null || filter.getNodeBusinessId() == null) {
            return List.of();
        }
        String measureTrackingIdPattern = toLikePattern(filter.getMeasureTrackingId());
        String measureNamePattern = toLikePattern(filter.getMeasureName());
        String whereClause = buildWhereClause(filter);
        Map<String, Object> params = buildBaseParams(filter, measureTrackingIdPattern, measureNamePattern);
        addKeywordParams(filter, params);
        TypedQuery<SystemLog> q =
                entityManager.createQuery("select sl" + BASE_FROM + whereClause + " order by sl.regDtm desc ", SystemLog.class);
        bindParams(q, params);
        return q.getResultList();
    }

    private static String buildWhereClause(SystemLogListFilter filter) {
        StringBuilder where = new StringBuilder(BASE_WHERE);
        appendKeywordWhere(filter, where);
        return where.toString();
    }

    private static void appendKeywordWhere(SystemLogListFilter filter, StringBuilder where) {
        if (filter.getKeyword() == null || filter.getKeyword().isBlank()) {
            return;
        }
        where.append(" and ( lower(nm.name) like :keywordPattern or lower(nm.trackingId) like :keywordPattern ");
        List<Long> ownerIds = filter.getKeywordOwnerIds();
        if (ownerIds != null && !ownerIds.isEmpty()) {
            where.append(" or nm.measureOwnerId in :keywordOwnerIds or sl.regId in :keywordRegIds ");
        }
        where.append(") ");
    }

    private static Map<String, Object> buildBaseParams(
            SystemLogListFilter filter, String measureTrackingIdPattern, String measureNamePattern) {
        Map<String, Object> params = new HashMap<>();
        params.put("nodeBusinessId", filter.getNodeBusinessId());
        params.put("userId", filter.getUserId());
        params.put("measureTrackingId", filter.getMeasureTrackingId());
        params.put("measureTrackingIdPattern", measureTrackingIdPattern);
        params.put("measureName", filter.getMeasureName());
        params.put("measureNamePattern", measureNamePattern);
        params.put("systemLogMenuTypeCode", filter.getSystemLogMenuTypeCode());
        params.put("systemLogActionTypeCode", filter.getSystemLogActionTypeCode());
        params.put("regDtmStart", filter.getRegDtmStart());
        params.put("regDtmEnd", filter.getRegDtmEnd());
        return params;
    }

    private static void addKeywordParams(SystemLogListFilter filter, Map<String, Object> params) {
        if (filter.getKeyword() == null || filter.getKeyword().isBlank()) {
            return;
        }
        String kw = filter.getKeyword().trim();
        params.put("keywordPattern", "%" + kw.toLowerCase() + "%");
        List<Long> ownerIds = filter.getKeywordOwnerIds();
        if (ownerIds != null && !ownerIds.isEmpty()) {
            params.put("keywordOwnerIds", ownerIds);
            params.put("keywordRegIds", ownerIds.stream().map(String::valueOf).toList());
        }
    }

    private static void bindParams(TypedQuery<?> query, Map<String, Object> params) {
        params.forEach(query::setParameter);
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
        if ("ip".equals(property)) {
            return "sl.ip " + direction;
        }
        if ("systemLogMenuTypeCode".equals(property) || "menuTypeCode".equals(property)
                || "systemLogMenuTypeName".equals(property) || "menuTypeName".equals(property)) {
            return resolveComCodeNameOrder("menuCc", lang) + " " + direction + ", sl.systemLogMenuTypeCode " + direction;
        }
        if ("systemLogActionTypeCode".equals(property) || "actionTypeCode".equals(property)
                || "systemLogActionTypeName".equals(property) || "actionTypeName".equals(property)) {
            return resolveComCodeNameOrder("actionCc", lang) + " " + direction + ", sl.systemLogActionTypeCode " + direction;
        }
        return null;
    }

    /**
     * {@link com.lge.winx.common.application.ComCodeQueryService} 의 resolveName 규칙과 맞춤:
     * en이면 name_en 우선(비어 있지 않을 때), 아니면 name만.
     */
    private String resolveComCodeNameOrder(String alias, String lang) {
        boolean useEn = lang != null && lang.trim().toLowerCase().startsWith("en");
        if (useEn) {
            return "coalesce(nullif(" + alias + ".nameEn, ''), nullif(" + alias + ".name, ''), '')";
        }
        return "coalesce(nullif(" + alias + ".name, ''), '')";
    }

    private String resolveLogDetailOrderExpression(String lang) {
        boolean useEn = lang != null && lang.trim().toLowerCase().startsWith("en");
        if (useEn) {
            return "coalesce(nullif(sl.logDetailEn, ''), sl.logDetail)";
        }
        return "coalesce(nullif(sl.logDetail, ''), sl.logDetailEn)";
    }
}
