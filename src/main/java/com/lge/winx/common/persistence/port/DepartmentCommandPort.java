package com.lge.winx.common.persistence.port;

import com.lge.winx.common.persistence.entity.Department;

public interface DepartmentCommandPort {

    Department save(Department entity);
}
