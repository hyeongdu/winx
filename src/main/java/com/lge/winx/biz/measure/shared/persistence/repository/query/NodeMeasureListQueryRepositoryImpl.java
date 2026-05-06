package com.lge.winx.biz.measure.shared.persistence.repository.query;

import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.shared.persistence.dto.MeasureOwnerTransferListItemDto;
import com.lge.winx.biz.measure.shared.persistence.dto.MeasureSubmissionBriefDto;
import com.lge.winx.biz.measure.shared.persistence.dto.MeasureTaskBriefDto;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureListItemDto;
import com.lge.winx.biz.measure.shared.persistence.dto.OwnerTransferListFilter;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmission;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.ComTaskStatusCode;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
public class NodeMeasureListQueryRepositoryImpl implements NodeMeasureListQueryRepository {

        @PersistenceContext
        private EntityManager entityManager;

        @Override
        public Page<NodeMeasureListItemDto> findAll(Pageable pageable, NodeMeasureListRequest request, LocalDate today, List<Long> ownerKeywordIds, List<String> departmentKeywordCodes) {
                boolean needsSubmissionJoin = pageable.getSort().stream()
                                .anyMatch(o -> "submission".equals(o.getProperty()));
                boolean needsTaskJoin = pageable.getSort().stream()
                                .anyMatch(o -> o.getProperty().startsWith("tasks."));
                boolean needsTodayParam = pageable.getSort().stream()
                                .anyMatch(o -> "tasks.days".equals(o.getProperty()));

                String from = " from NodeMeasure n " +
                                "join NodeInitiative ni on ni.id = n.nodeInitiativeId " +
                                "left join NodeProject np on np.id = ni.nodeProjectId " +
                                "left join NodeWorkstream nw on (nw.id = ni.nodeWorkstreamId or nw.id = np.nodeWorkstreamId) " +
                                "left join NodeModule nm on nm.id = nw.nodeModuleId " +
                                (needsSubmissionJoin
                                        ? "left join MeasureSubmission ms on ms.nodeMeasureId = n.id and ms.year = :subYear and ms.month = :subMonth "
                                        : "") +
                                (needsTaskJoin
                                        ? "left join MeasureTask t on t.nodeMeasureId = n.id " +
                                                "and t.taskStatusCode = :taskStatusCode " +
                                                "and not exists (" +
                                                "  select 1 from MeasureTask t2 " +
                                                "  where t2.nodeMeasureId = t.nodeMeasureId " +
                                                "  and t2.taskStatusCode = :taskStatusCode " +
                                                "  and t2.trackingId < t.trackingId) "
                                        : "");

                boolean hasOwnerKeywordIds = ownerKeywordIds != null && !ownerKeywordIds.isEmpty();
                boolean hasDeptKeywordCodes = departmentKeywordCodes != null && !departmentKeywordCodes.isEmpty();

                String where = " where n.nodeBusinessId = :businessId" +
                                " and n.isActive = true" +
                                " and (:moduleId is null or nm.id = :moduleId)" +
                                " and (:workstreamId is null or nw.id = :workstreamId)" +
                                " and (:projectId is null or np.id = :projectId)" +
                                " and (:initiativeId is null or ni.id = :initiativeId)" +
                                " and (:ownerId is null or n.measureOwnerId = :ownerId)" +
                                " and (:status is null or n.measureStatusCode = :status)" +
                                " and (:level is null or n.measureLevelCode = :level)" +
                                " and (:keyword is null or lower(n.trackingId) like lower(:keywordLike) or lower(n.name) like lower(:keywordLike)" +
                                (hasOwnerKeywordIds ? " or n.measureOwnerId in :ownerKeywordIds" : "") +
                                (hasDeptKeywordCodes ? " or n.departmentCode in :departmentKeywordCodes" : "") +
                                ")" +
                                " and (:year is null or n.startYear is null or n.endYear is null or (n.startYear <= :year and n.endYear >= :year))";
                String orderBy = buildMeasureListOrderBy(pageable);

                String keyword = (request.getKeyword() != null && !request.getKeyword().isBlank())
                                ? request.getKeyword().trim() : null;
                String keywordLike = keyword != null ? "%" + keyword + "%" : null;

                var measuresQuery = entityManager.createQuery(
                                "select distinct n" + from + where + orderBy, NodeMeasure.class)
                                .setParameter("businessId", request.getBusinessId())
                                .setParameter("moduleId", request.getModuleId())
                                .setParameter("workstreamId", request.getWorkstreamId())
                                .setParameter("projectId", request.getProjectId())
                                .setParameter("initiativeId", request.getInitiativeId())
                                .setParameter("ownerId", request.getOwnerId())
                                .setParameter("status", request.getStatus())
                                .setParameter("level", request.getLevel())
                                .setParameter("keyword", keyword)
                                .setParameter("keywordLike", keywordLike)
                                .setParameter("year", request.getYear());
                if (hasOwnerKeywordIds) {
                        measuresQuery.setParameter("ownerKeywordIds", ownerKeywordIds);
                }
                if (hasDeptKeywordCodes) {
                        measuresQuery.setParameter("departmentKeywordCodes", departmentKeywordCodes);
                }
                if (needsSubmissionJoin) {
                        measuresQuery.setParameter("subYear", today.getYear());
                        measuresQuery.setParameter("subMonth", today.getMonthValue());
                }
                if (needsTaskJoin) {
                        measuresQuery.setParameter("taskStatusCode", ComTaskStatusCode.STARTED.getCode());
                }
                if (needsTodayParam) {
                        measuresQuery.setParameter("today", today);
                }
                List<NodeMeasure> measures = measuresQuery
                                .setFirstResult((int) pageable.getOffset())
                                .setMaxResults(pageable.getPageSize())
                                .getResultList();

                var countQuery = entityManager.createQuery(
                                "select count(distinct n.id)" + from + where, Long.class)
                                .setParameter("businessId", request.getBusinessId())
                                .setParameter("moduleId", request.getModuleId())
                                .setParameter("workstreamId", request.getWorkstreamId())
                                .setParameter("projectId", request.getProjectId())
                                .setParameter("initiativeId", request.getInitiativeId())
                                .setParameter("ownerId", request.getOwnerId())
                                .setParameter("status", request.getStatus())
                                .setParameter("level", request.getLevel())
                                .setParameter("keyword", keyword)
                                .setParameter("keywordLike", keywordLike)
                                .setParameter("year", request.getYear());
                if (hasOwnerKeywordIds) {
                        countQuery.setParameter("ownerKeywordIds", ownerKeywordIds);
                }
                if (hasDeptKeywordCodes) {
                        countQuery.setParameter("departmentKeywordCodes", departmentKeywordCodes);
                }
                if (needsSubmissionJoin) {
                        countQuery.setParameter("subYear", today.getYear());
                        countQuery.setParameter("subMonth", today.getMonthValue());
                }
                if (needsTaskJoin) {
                        countQuery.setParameter("taskStatusCode", ComTaskStatusCode.STARTED.getCode());
                }
                Long total = countQuery.getSingleResult();

                List<Long> ids = measures.stream().map(NodeMeasure::getId).toList();
                Map<Long, MeasureSubmissionBriefDto> submissionByMeasureId = findSubmissionByMeasureId(ids, today);
                List<Long> nonDropIds = measures.stream()
                                .filter(m -> !ComMeasureStatusCode.DROP.getCode().equals(m.getMeasureStatusCode()))
                                .map(NodeMeasure::getId)
                                .toList();
                Map<Long, List<MeasureTaskBriefDto>> tasksByMeasureId = findTasksByMeasureId(nonDropIds);

                List<NodeMeasureListItemDto> content = measures.stream()
                                .map(measure -> toDto(measure,
                                                submissionByMeasureId.get(measure.getId()),
                                                tasksByMeasureId.get(measure.getId())))
                                .toList();

                return new PageImpl<>(content, pageable, total == null ? 0L : total);
        }

        private String buildOrderBy(Pageable pageable) {
                if (pageable.getSort().isUnsorted()) {
                        return " order by n.regDtm desc";
                }
                String orderBy = pageable.getSort().stream()
                                .map(order -> "n." + order.getProperty() + " "
                                                + order.getDirection().name().toLowerCase())
                                .collect(Collectors.joining(", "));
                return " order by " + orderBy;
        }

        private String buildMeasureListOrderBy(Pageable pageable) {
                if (pageable.getSort().isUnsorted()) {
                        return " order by n.regDtm desc";
                }
                String orderBy = pageable.getSort().stream()
                                .map(this::toOrderClause)
                                .collect(Collectors.joining(", "));
                return " order by " + orderBy;
        }

        private String toOrderClause(Sort.Order order) {
                String expr = toMeasureListSortExpression(order.getProperty());
                String dir = order.getDirection().name().toLowerCase();
                return isNullableSort(order.getProperty()) ? expr + " " + dir + " nulls last" : expr + " " + dir;
        }

        private boolean isNullableSort(String property) {
                return switch (property) {
                        case "submission", "tasks.action", "tasks.startDate", "tasks.endDate", "tasks.days",
                                "updDtm" -> true;
                        default -> false;
                };
        }

        private String toMeasureListSortExpression(String property) {
                return switch (property) {
                        case "submission" -> "case when n.measureLevelCode in ('00', '01') or n.measureStatusCode in ('01', '02') then null else ms.submittedDate end";
                        case "tasks.action" -> "case when n.measureStatusCode = '02' then null else t.action end";
                        case "tasks.startDate" -> "case when n.measureStatusCode = '02' then null else t.startDate end";
                        case "tasks.endDate" -> "case when n.measureStatusCode = '02' then null else t.endDate end";
                        case "tasks.days" -> "case when n.measureStatusCode = '02' then null else function('DATEDIFF', :today, t.endDate) end";
                        default -> "n." + property;
                };
        }

        private Map<Long, MeasureSubmissionBriefDto> findSubmissionByMeasureId(List<Long> ids, LocalDate today) {
                if (ids.isEmpty()) {
                        return Map.of();
                }

                List<MeasureSubmission> submissions = entityManager.createQuery(
                                "select ms from MeasureSubmission ms " +
                                                "where ms.nodeMeasureId in :ids and ms.year = :year and ms.month = :month",
                                MeasureSubmission.class)
                                .setParameter("ids", ids)
                                .setParameter("year", today.getYear())
                                .setParameter("month", today.getMonthValue())
                                .getResultList();

                return submissions.stream()
                                .collect(Collectors.groupingBy(
                                                MeasureSubmission::getNodeMeasureId,
                                                Collectors.collectingAndThen(
                                                                Collectors.maxBy(Comparator.comparing(
                                                                                MeasureSubmission::getSubmittedDate)),
                                                                opt -> opt.map(this::toSubmissionDto).orElse(null))));
        }

        private Map<Long, List<MeasureTaskBriefDto>> findTasksByMeasureId(List<Long> ids) {
                if (ids.isEmpty()) {
                        return Map.of();
                }
                List<MeasureTask> tasks = entityManager.createQuery(
                                "select t from MeasureTask t " +
                                                "where t.nodeMeasureId in :ids " +
                                                "and t.taskStatusCode = :statusCode " +
                                                "and not exists (" +
                                                "  select 1 from MeasureTask t2 " +
                                                "  where t2.nodeMeasureId = t.nodeMeasureId " +
                                                "    and t2.taskStatusCode = :statusCode " +
                                                "    and t2.trackingId < t.trackingId" +
                                                ")",
                                MeasureTask.class)
                                .setParameter("ids", ids)
                                .setParameter("statusCode", ComTaskStatusCode.STARTED.getCode())
                                .getResultList();

                return tasks.stream()
                                .collect(Collectors.toMap(
                                                MeasureTask::getNodeMeasureId,
                                                task -> List.of(toTaskDto(task)),
                                                (existing, replacement) -> existing));
        }

        private NodeMeasureListItemDto toDto(NodeMeasure measure,
                        MeasureSubmissionBriefDto submission,
                        List<MeasureTaskBriefDto> tasks) {
                NodeMeasureListItemDto dto = new NodeMeasureListItemDto();
                dto.setId(measure.getId());
                dto.setTrackingId(measure.getTrackingId());
                dto.setName(measure.getName());
                dto.setMeasureLevelCode(measure.getMeasureLevelCode());
                dto.setMeasureStatusCode(measure.getMeasureStatusCode());
                dto.setMeasureOwnerId(measure.getMeasureOwnerId());
                dto.setDepartmentCode(measure.getDepartmentCode());
                dto.setCurrencyCode(measure.getCurrencyCode());
                dto.setRegDtm(measure.getRegDtm());
                dto.setUpdDtm(measure.getUpdDtm());
                dto.setIsSecure(measure.getIsSecure());
                dto.setSubmission(submission);
                dto.setTasks(tasks);
                return dto;
        }

        private MeasureSubmissionBriefDto toSubmissionDto(MeasureSubmission submission) {
                MeasureSubmissionBriefDto dto = new MeasureSubmissionBriefDto();
                dto.setSubmittedDate(submission.getSubmittedDate());
                return dto;
        }

        private MeasureTaskBriefDto toTaskDto(MeasureTask task) {
                return new MeasureTaskBriefDto(task.getAction(), task.getStartDate(), task.getEndDate());
        }

        @Override
        public Page<MeasureOwnerTransferListItemDto> findForOwnerTransferList(Pageable pageable,
                        OwnerTransferListFilter filter) {
                String from = " from NodeMeasure n ";
                StringBuilder where = new StringBuilder(
                                " where n.nodeBusinessId = :nodeBusinessId and n.isActive = true " +
                                                "and n.measureLevelCode not in ('00', '04') " +
                                                "and n.measureStatusCode not in ('01', '02') ");
                // Do not use "(:initiativeIds is null or n.nodeInitiativeId in :initiativeIds)" — Hibernate 6
                // infers :initiativeIds as Long from the path and fails to bind a collection for IN.
                List<Long> initiativeIds = filter.getInitiativeIds();
                if (initiativeIds != null) {
                        where.append(" and n.nodeInitiativeId in :initiativeIds");
                }
                where.append(" and (:restrictToContextUser = false or n.measureOwnerId = :contextUserId)");

                String keywordParam = (filter.getKeyword() != null && !filter.getKeyword().isBlank())
                                ? filter.getKeyword().trim()
                                : null;
                String keywordLike = keywordParam != null ? "%" + keywordParam + "%" : null;
                boolean hasKeywordOwnerIds = filter.getKeywordOwnerIds() != null && !filter.getKeywordOwnerIds().isEmpty();

                if (keywordParam != null) {
                        if (hasKeywordOwnerIds) {
                                where.append(" and (lower(n.name) like lower(:keywordLike) or lower(n.trackingId) like lower(:keywordLike) or n.measureOwnerId in :keywordOwnerIds)");
                        } else {
                                where.append(" and (lower(n.name) like lower(:keywordLike) or lower(n.trackingId) like lower(:keywordLike))");
                        }
                }

                String orderBy = buildOrderBy(pageable);

                var query = entityManager.createQuery(
                                "select distinct n" + from + where + orderBy, NodeMeasure.class);
                query.setParameter("nodeBusinessId", filter.getNodeBusinessId());
                if (initiativeIds != null) {
                        query.setParameter("initiativeIds", initiativeIds);
                }
                query.setParameter("restrictToContextUser", filter.isRestrictToContextUser());
                query.setParameter("contextUserId", filter.getContextUserId());
                if (keywordParam != null) {
                        query.setParameter("keywordLike", keywordLike);
                        if (hasKeywordOwnerIds) {
                                query.setParameter("keywordOwnerIds", filter.getKeywordOwnerIds());
                        }
                }
                query.setFirstResult((int) pageable.getOffset());
                query.setMaxResults(pageable.getPageSize());
                List<NodeMeasure> measures = query.getResultList();

                var countQuery = entityManager.createQuery(
                                "select count(distinct n.id)" + from + where, Long.class);
                countQuery.setParameter("nodeBusinessId", filter.getNodeBusinessId());
                if (initiativeIds != null) {
                        countQuery.setParameter("initiativeIds", initiativeIds);
                }
                countQuery.setParameter("restrictToContextUser", filter.isRestrictToContextUser());
                countQuery.setParameter("contextUserId", filter.getContextUserId());
                if (keywordParam != null) {
                        countQuery.setParameter("keywordLike", keywordLike);
                        if (hasKeywordOwnerIds) {
                                countQuery.setParameter("keywordOwnerIds", filter.getKeywordOwnerIds());
                        }
                }
                Long total = countQuery.getSingleResult();

                List<MeasureOwnerTransferListItemDto> content = measures.stream()
                                .map(this::toOwnerTransferItemDto)
                                .toList();
                return new PageImpl<>(content, pageable, total != null ? total : 0L);
        }

        private MeasureOwnerTransferListItemDto toOwnerTransferItemDto(NodeMeasure n) {
                MeasureOwnerTransferListItemDto dto = new MeasureOwnerTransferListItemDto();
                dto.setId(n.getId());
                dto.setTrackingId(n.getTrackingId());
                dto.setName(n.getName());
                dto.setMeasureLevelCode(n.getMeasureLevelCode());
                dto.setMeasureStatusCode(n.getMeasureStatusCode());
                dto.setMeasureOwnerId(n.getMeasureOwnerId());
                dto.setNodeInitiativeId(n.getNodeInitiativeId());
                dto.setIsSecure(n.getIsSecure());
                dto.setRegDtm(n.getRegDtm());
                dto.setUpdDtm(n.getUpdDtm());
                return dto;
        }
}
