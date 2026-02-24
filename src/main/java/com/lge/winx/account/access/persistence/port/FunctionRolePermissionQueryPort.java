package com.lge.winx.account.access.persistence.port;

import java.util.List;

public interface FunctionRolePermissionQueryPort {

    boolean existsAccessible(String roleCode, String functionCode);

    List<String> findAccessibleRoleCodesByFunctionCode(String functionCode);
}
