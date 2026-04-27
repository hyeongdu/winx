package com.lge.winx.biz.biznodes.application.dto;

public record NodeStaffingChangeDecision(
        boolean pmoChanged,
        boolean moduleLeaderChanged,
        boolean moduleControllerChanged,
        boolean boardCoachChanged,
        boolean detachedChanged
) {

    public boolean isNoOp() {
        return !staffingChanged() && !detachedChanged;
    }

    public boolean staffingChanged() {
        return pmoChanged || moduleLeaderChanged || moduleControllerChanged || boardCoachChanged;
    }
}
