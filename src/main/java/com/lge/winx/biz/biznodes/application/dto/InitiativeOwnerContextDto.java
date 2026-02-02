package com.lge.winx.biz.biznodes.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@ToString
public class InitiativeOwnerContextDto {
    private Long pmoId;
    private Long moduleControllerId;
    private Long boardCoachId;
    private Long moduleLeaderId;

    public InitiativeOwnerContextDto(Long pmoId, Long moduleControllerId, Long boardCoachId, Long moduleLeaderId) {
        this.pmoId = pmoId;
        this.moduleControllerId = moduleControllerId;
        this.boardCoachId = boardCoachId;
        this.moduleLeaderId = moduleLeaderId;
    }
}