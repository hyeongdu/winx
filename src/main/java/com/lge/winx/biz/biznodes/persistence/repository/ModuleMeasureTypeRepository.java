package com.lge.winx.biz.biznodes.persistence.repository;

import com.lge.winx.biz.biznodes.persistence.entity.ModuleMeasureType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModuleMeasureTypeRepository extends JpaRepository<ModuleMeasureType, Long> {

    List<ModuleMeasureType> findByNodeModuleId(Long nodeModuleId);

    void deleteByNodeModuleIdAndMeasureTypeCodeIn(Long nodeModuleId, Collection<String> measureTypeCodes);
}