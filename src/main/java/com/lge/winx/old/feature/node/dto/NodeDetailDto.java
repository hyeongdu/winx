package com.lge.winx.old.feature.node.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NodeDetailDto {
    private Long id;
    private String name;
    private String description;
    private String nodeType;
    
    // 승인권자 정보
    private String moduleLeaderId;
    private String boardCoachId;
    private String pmoId;
    private String controllerId;
    
    private LocalDateTime registeredDate;
    private LocalDateTime modifiedDate;
}

