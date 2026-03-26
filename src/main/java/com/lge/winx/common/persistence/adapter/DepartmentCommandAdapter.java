package com.lge.winx.common.persistence.adapter;

import com.lge.winx.common.persistence.entity.Department;
import com.lge.winx.common.persistence.port.DepartmentCommandPort;
import com.lge.winx.common.persistence.repository.DepartmentJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class DepartmentCommandAdapter implements DepartmentCommandPort {

    private final DepartmentJpaRepository departmentJpaRepository;

    @Override
    public Department save(Department entity) {
        return departmentJpaRepository.save(entity);
    }
}
