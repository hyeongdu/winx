package com.lge.winx.biz.biznodes.application.dto;

public record RequestedStaffing(
        Long pmoId,
        Long moduleLeaderId,
        Long moduleControllerId,
        Long boardCoachId,
        Boolean isAuthInheritanceDetached
) {

    public static RequestedStaffing from(NodeStaffingUpdateCommand command) {
        return new RequestedStaffing(
                command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId(),
                command.getIsAuthInheritanceDetached()
        );
    }

    public static RequestedStaffing from(NodeCreateCommand command) {
        return new RequestedStaffing(
                command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId(),
                command.getIsAuthInheritanceDetached()
        );
    }
}
