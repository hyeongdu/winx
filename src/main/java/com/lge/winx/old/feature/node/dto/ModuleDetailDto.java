package com.lge.winx.old.feature.node.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ModuleDetailDto {

    private Long id;
    private String name;
    private String description;

    // 부모 노드 정보
    private Long folderId;
    private String folderName;

    // Module Leader 정보
    private String moduleLeaderId;
    private String moduleLeaderName;

    // Creator 정보
    private String creatorId;
    private String creatorName;

    private LocalDateTime registeredDate;
    private LocalDateTime modifiedDate;
}
