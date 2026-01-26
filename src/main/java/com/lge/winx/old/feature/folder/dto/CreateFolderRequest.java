package com.lge.winx.old.feature.folder.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateFolderRequest {
    private String name;
    private String description;
    private Long parentFolderId; // null for top-level folders
    private String creatorId;
    private String pmoId; // Only for top-level folders
}
