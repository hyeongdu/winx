package com.lge.winx.account.access.persistence.adapter;

import com.lge.winx.account.access.persistence.port.FunctionRolePermissionQueryPort;
import com.lge.winx.account.access.persistence.repository.FunctionRolePermissionRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class FunctionRolePermissionQueryAdapter implements FunctionRolePermissionQueryPort {

    private final FunctionRolePermissionRepository functionRolePermissionRepository;

    @Override
    public boolean existsAccessible(String roleCode, String functionCode) {
        return functionRolePermissionRepository.existsAccessible(roleCode, functionCode);
    }

    @Override
    public List<String> findAccessibleRoleCodesByFunctionCode(String functionCode) {
        return functionRolePermissionRepository.findAccessibleRoleCodesByFunctionCode(functionCode);
    }
}
