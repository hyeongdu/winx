package com.lge.winx.common.persistence.port;

import com.lge.winx.common.persistence.entity.Department;
import java.util.Optional;

public interface DepartmentQueryPort {

    Optional<Department> findByName(String name);

    Optional<Department> findByCode(String code);

    Optional<Department> findTopByCodePrefix(String prefix);
}
