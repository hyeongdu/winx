package com.lge.winx.biz.biznodes.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class NodePathItemDto {
    private Long id;
    private String name;

    public NodePathItemDto(Long id, String name) {
        this.id = id;
        this.name = name;
    }

    public static NodePathItemDto of(Long id, String name) {
        return new NodePathItemDto(id, name);
    }
}
