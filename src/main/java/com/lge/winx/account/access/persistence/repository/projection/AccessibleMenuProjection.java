package com.lge.winx.account.access.persistence.repository.projection;

public interface AccessibleMenuProjection {

    String getCode();

    String getName();

    String getParentCode();

    Integer getLevel();
}
