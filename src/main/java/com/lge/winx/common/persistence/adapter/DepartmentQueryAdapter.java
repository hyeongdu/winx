package com.lge.winx.common.persistence.adapter;

import com.lge.winx.common.persistence.entity.Department;
import com.lge.winx.common.persistence.port.DepartmentQueryPort;
import com.lge.winx.common.persistence.repository.DepartmentJpaRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class DepartmentQueryAdapter implements DepartmentQueryPort {

    private final DepartmentJpaRepository departmentJpaRepository;

    @Override
    public Optional<Department> findByName(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return departmentJpaRepository.findFirstByName(name.trim());
    }

    @Override
    public Optional<Department> findByCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return departmentJpaRepository.findById(code.trim());
    }

    @Override
    public Optional<Department> findTopByCodePrefix(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            return Optional.empty();
        }
        return departmentJpaRepository.findTopByCodeStartingWithOrderByCodeDesc(prefix.trim());
    }
}
