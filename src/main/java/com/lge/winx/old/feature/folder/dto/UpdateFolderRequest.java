package com.lge.winx.old.feature.folder.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateFolderRequest {
    private String name;
    private String description;
    private String pmoId;
    private Boolean isVisible; // PMO 담당자 ID
}
