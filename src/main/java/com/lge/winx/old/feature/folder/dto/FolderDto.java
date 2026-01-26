package com.lge.winx.old.feature.folder.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FolderDto {

    private Long id;
    private String name;
    private String description;
    private Long parentFolderId;
    private Integer level;
    private Boolean useYn;
    private Boolean isVisible;
    private Integer sortOrder;
    private LocalDateTime registeredDate;
    private LocalDateTime modifiedDate;
    private String pmoId;
    private String pmoName;
}
