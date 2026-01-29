package com.lge.winx.common.persistence.repository;

import com.lge.winx.common.persistence.entity.ComGroupCode;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ComGroupCodeJpaRepository extends JpaRepository<ComGroupCode, String> {

    List<ComGroupCode> findByIsActiveTrueOrderByGroupCodeAsc();
}
