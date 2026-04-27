package com.lge.winx.biz.biznodes.api.mapper;

import com.lge.winx.biz.biznodes.api.dto.NodePathItemResponse;
import com.lge.winx.biz.biznodes.api.dto.NodePathResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeStaffingCandidatesResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeStaffingContextResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeStaffingResponse;
import com.lge.winx.biz.biznodes.api.dto.StaffingUserResponse;
import com.lge.winx.biz.biznodes.api.dto.CodeNameResponse;
import com.lge.winx.biz.biznodes.application.dto.CodeNameDto;
import com.lge.winx.biz.biznodes.application.dto.NodePathDto;
import com.lge.winx.biz.biznodes.application.dto.NodePathItemDto;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingCandidatesDto;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingContextDto;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingDto;
import com.lge.winx.biz.biznodes.application.dto.StaffingUserDto;
import java.util.List;

public final class NodeStaffingContextMapper {

    private NodeStaffingContextMapper() {
    }

    public static NodeStaffingContextResponse toResponse(NodeStaffingContextDto context) {
        return new NodeStaffingContextResponse(
                context.getNodeType(),
                context.getNodeId(),
                context.getNodeName(),
                toResponse(context.getPath()),
                toResponse(context.getStaffing()),
                toResponse(context.getCandidates()),
                context.getIsAuthInheritanceDetached());
    }

    private static NodePathResponse toResponse(NodePathDto path) {
        if (path == null) {
            return null;
        }
        NodePathResponse response = new NodePathResponse();
        response.setBusiness(toResponse(path.getBusiness()));
        response.setFolder(toResponse(path.getFolder()));
        response.setModule(toResponse(path.getModule()));
        response.setWorkstream(toResponse(path.getWorkstream()));
        response.setProject(toResponse(path.getProject()));
        response.setInitiative(toResponse(path.getInitiative()));
        response.setMeasure(toResponse(path.getMeasure()));
        return response;
    }

    private static NodePathItemResponse toResponse(NodePathItemDto item) {
        if (item == null) {
            return null;
        }
        return new NodePathItemResponse(item.getId(), item.getName());
    }

    private static NodeStaffingResponse toResponse(NodeStaffingDto staffing) {
        if (staffing == null) {
            return null;
        }
        NodeStaffingResponse response = new NodeStaffingResponse();
        response.setPmo(toResponse(staffing.getPmo()));
        response.setModuleLeader(toResponse(staffing.getModuleLeader()));
        response.setModuleController(toResponse(staffing.getModuleController()));
        response.setBoardCoach(toResponse(staffing.getBoardCoach()));
        response.setMeasureOwner(toResponse(staffing.getMeasureOwner()));
        return response;
    }

    private static NodeStaffingCandidatesResponse toResponse(NodeStaffingCandidatesDto candidates) {
        if (candidates == null) {
            return null;
        }
        NodeStaffingCandidatesResponse response = new NodeStaffingCandidatesResponse();
        response.setPmo(toResponseList(candidates.getPmo()));
        response.setModuleLeader(toResponseList(candidates.getModuleLeader()));
        response.setModuleController(toResponseList(candidates.getModuleController()));
        response.setBoardCoach(toResponseList(candidates.getBoardCoach()));
        response.setMeasureOwner(toResponseList(candidates.getMeasureOwner()));
        return response;
    }

    private static List<StaffingUserResponse> toResponseList(List<StaffingUserDto> users) {
        if (users == null) {
            return null;
        }
        return users.stream().map(NodeStaffingContextMapper::toResponse).toList();
    }

    private static StaffingUserResponse toResponse(StaffingUserDto user) {
        if (user == null) {
            return null;
        }
        return new StaffingUserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                toResponse(user.getDepartment()),
                toResponse(user.getLegalEntity()),
                toResponse(user.getPosition()),
                toResponse(user.getRole()),
                user.getEligible());
    }

    private static CodeNameResponse toResponse(CodeNameDto dto) {
        if (dto == null) {
            return null;
        }
        return new CodeNameResponse(dto.getCode(), dto.getName());
    }
}
