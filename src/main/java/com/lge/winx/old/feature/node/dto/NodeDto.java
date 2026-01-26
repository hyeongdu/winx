package com.lge.winx.old.feature.node.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NodeDto {

    private Long id;
    private String name;
    private String type; // "folder", "module", "workstream", "project", "measure"
    private Integer level;
    private Integer gateLevel; // Measure의 경우 gate step
    private String folderPath;
    private String hierarchyPath;
    private List<NodeDto> children = new ArrayList<>();

    public NodeDto(Long id, String name, String type, Integer level) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.level = level;
        this.children = new ArrayList<>();
    }
}
