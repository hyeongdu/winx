package com.lge.winx.biz.biznodes.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class NodePathDto {
    private NodePathItemDto business;
    private NodePathItemDto folder;
    private NodePathItemDto module;
    private NodePathItemDto workstream;
    private NodePathItemDto project;
    private NodePathItemDto initiative;
    private NodePathItemDto measure;
}
