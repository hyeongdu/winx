package com.lge.winx.account.access.persistence.entity;

import java.io.Serializable;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@EqualsAndHashCode
public class FunctionRolePermissionId implements Serializable {
    private String roleCode;
    private String functionCode;
}
