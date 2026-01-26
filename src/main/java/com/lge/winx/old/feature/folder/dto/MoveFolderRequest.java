package com.lge.winx.old.feature.folder.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MoveFolderRequest {
    private Long newParentFolderId; // null to move to top level
}
