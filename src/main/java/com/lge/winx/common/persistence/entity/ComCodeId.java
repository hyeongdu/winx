package com.lge.winx.common.persistence.entity;

import java.io.Serializable;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@EqualsAndHashCode
public class ComCodeId implements Serializable {
    private String groupCode;
    private String code;
}
