package com.lge.winx.biz.measure.shared.persistence.repository.query;

import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.shared.persistence.dto.MeasureSubmissionBriefDto;
import com.lge.winx.biz.measure.shared.persistence.dto.MeasureTaskBriefDto;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureListItemDto;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmission;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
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
import org.springframework.stereotype.Repository;

@Repository
public class NodeMeasureListQueryRepositoryImpl implements NodeMeasureListQueryRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Page<NodeMeasureListItemDto> findAll(Pageable pageable, NodeMeasureListRequest request, LocalDate today) {
        String from = " from NodeMeasure n " +
                "join NodeInitiative ni on ni.id = n.nodeInitiativeId " +
                "left join NodeProject np on np.id = ni.nodeProjectId " +
                "left join NodeWorkstream nw on (nw.id = ni.nodeWorkstreamId or nw.id = np.nodeWorkstreamId) " +
                "left join NodeModule nm on nm.id = nw.nodeModuleId ";
        String where = " where n.nodeBusinessId = :businessId" +
                " and (:moduleId is null or nm.id = :moduleId)" +
                " and (:workstreamId is null or nw.id = :workstreamId)" +
                " and (:projectId is null or np.id = :projectId)" +
                " and (:initiativeId is null or ni.id = :initiativeId)" +
                " and (:ownerId is null or n.measureOwnerId = :ownerId)";
        String orderBy = buildOrderBy(pageable);

        List<NodeMeasure> measures = entityManager.createQuery(
                        "select distinct n" + from + where + orderBy, NodeMeasure.class)
                .setParameter("businessId", request.getBusinessId())
                .setParameter("moduleId", request.getModuleId())
                .setParameter("workstreamId", request.getWorkstreamId())
                .setParameter("projectId", request.getProjectId())
                .setParameter("initiativeId", request.getInitiativeId())
                .setParameter("ownerId", request.getOwnerId())
                .setFirstResult((int) pageable.getOffset())
                .setMaxResults(pageable.getPageSize())
                .getResultList();

        Long total = entityManager.createQuery(
                        "select count(distinct n.id)" + from + where, Long.class)
                .setParameter("businessId", request.getBusinessId())
                .setParameter("moduleId", request.getModuleId())
                .setParameter("workstreamId", request.getWorkstreamId())
                .setParameter("projectId", request.getProjectId())
                .setParameter("initiativeId", request.getInitiativeId())
                .setParameter("ownerId", request.getOwnerId())
                .getSingleResult();

        List<Long> ids = measures.stream().map(NodeMeasure::getId).toList();
        Map<Long, MeasureSubmissionBriefDto> submissionByMeasureId =
                findSubmissionByMeasureId(ids, today);
        Map<Long, List<MeasureTaskBriefDto>> tasksByMeasureId =
                findTasksByMeasureId(ids);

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
                .map(order -> "n." + order.getProperty() + " " + order.getDirection().name().toLowerCase())
                .collect(Collectors.joining(", "));
        return " order by " + orderBy;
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
                                Collectors.maxBy(Comparator.comparing(MeasureSubmission::getSubmittedDate)),
                                opt -> opt.map(this::toSubmissionDto).orElse(null)
                        )
                ));
    }

    private Map<Long, List<MeasureTaskBriefDto>> findTasksByMeasureId(List<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        List<MeasureTask> tasks = entityManager.createQuery(
                        "select t from MeasureTask t " +
                                "where t.nodeMeasureId in :ids " +
                                "and not exists (" +
                                "  select 1 from MeasureTask t2 " +
                                "  where t2.nodeMeasureId = t.nodeMeasureId " +
                                "    and (t2.regDtm > t.regDtm or (t2.regDtm = t.regDtm and t2.id > t.id))" +
                                ")",
                        MeasureTask.class)
                .setParameter("ids", ids)
                .getResultList();

        return tasks.stream()
                .collect(Collectors.toMap(
                        MeasureTask::getNodeMeasureId,
                        task -> List.of(toTaskDto(task)),
                        (existing, replacement) -> existing
                ));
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
        dto.setRegDtm(measure.getRegDtm());
        dto.setUpdDtm(measure.getUpdDtm());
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
        MeasureTaskBriefDto dto = new MeasureTaskBriefDto();
        dto.setAction(task.getTaskStatusCode());
        dto.setStartDate(task.getStartDate());
        dto.setEndDate(task.getEndDate());
        return dto;
    }
}
