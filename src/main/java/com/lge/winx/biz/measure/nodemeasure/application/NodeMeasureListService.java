package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureListUseCase;
import com.lge.winx.biz.measure.shared.persistence.dto.MeasureSubmissionBriefDto;
import com.lge.winx.biz.measure.shared.persistence.dto.MeasureTaskBriefDto;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureListItemDto;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.paging.PageSortUtil;

import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NodeMeasureListService implements NodeMeasureListUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;

    private static final List<String> ALLOWED_SORT_FIELDS = List.of("regDtm");

    @Override
    public Page<NodeMeasureListResponse> getMeasures(NodeMeasureListRequest request) {
        // TODO: validate moduleId, workstream, project, initiative, owner, department

        var pageable = PageRequest.of(request.getPage(), request.getSize(), parseSort(request.getSort()));
        PageSortUtil.validateSort(pageable, ALLOWED_SORT_FIELDS);

        return nodeMeasureQueryPort.findAll(pageable, request)
                .map(this::toResponse);
    }

    private Sort parseSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by(Sort.Direction.DESC, "regDtm");
        }
        String[] parts = sort.split(",", 2);
        String property = parts[0].trim();
        Sort.Direction direction =
                (parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim()))
                        ? Sort.Direction.ASC
                        : Sort.Direction.DESC;
        return Sort.by(direction, property);
    }

    private NodeMeasureListResponse toResponse(NodeMeasureListItemDto dto) {
        NodeMeasureListResponse response = new NodeMeasureListResponse();
        response.setId(dto.getId());
        response.setTrackingId(dto.getTrackingId());
        response.setName(dto.getName());
        response.setApprovalInfo(toApprovalInfo(dto));
        response.setMeasureOwnerId(dto.getMeasureOwnerId());
        response.setSubmission(toSubmissionResponse(dto.getSubmission()));
        response.setTasks(dto.getTasks() == null
                ? null
                : dto.getTasks().stream().map(this::toTaskResponse).toList());
        return response;
    }

    private NodeMeasureListResponse.ApprovalInfo toApprovalInfo(NodeMeasureListItemDto dto) {
        NodeMeasureListResponse.ApprovalInfo approvalInfo = new NodeMeasureListResponse.ApprovalInfo();
        approvalInfo.setMeasureLevelCode(toGateLevel(dto.getMeasureLevelCode()));
        approvalInfo.setApprovedDate(LocalDate.now());
        return approvalInfo;
    }

    private String toGateLevel(String measureLevelCode) {
        if (measureLevelCode == null || measureLevelCode.isBlank()) {
            return null;
        }
        return MeasureLevelCode.fromCode(measureLevelCode).getGateLevelName();
    }

    private NodeMeasureListResponse.SubmissionResponse toSubmissionResponse(MeasureSubmissionBriefDto dto) {
        if (dto == null) {
            return null;
        }
        NodeMeasureListResponse.SubmissionResponse response = new NodeMeasureListResponse.SubmissionResponse();
        response.setSubmittedDate(dto.getSubmittedDate());
        return response;
    }

    private NodeMeasureListResponse.TaskResponse toTaskResponse(MeasureTaskBriefDto dto) {
        NodeMeasureListResponse.TaskResponse response = new NodeMeasureListResponse.TaskResponse();
        response.setAction(dto.getAction());
        response.setStartDate(dto.getStartDate());
        response.setEndDate(dto.getEndDate());
        return response;
    }
}
