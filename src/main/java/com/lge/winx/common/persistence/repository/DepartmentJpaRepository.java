package com.lge.winx.common.persistence.repository;

import com.lge.winx.common.persistence.entity.Department;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DepartmentJpaRepository extends JpaRepository<Department, String> {

    List<Department> findByIsActiveTrueOrderBySortOrderAsc();

    Optional<Department> findFirstByName(String name);

    Optional<Department> findTopByCodeStartingWithOrderByCodeDesc(String prefix);
}
