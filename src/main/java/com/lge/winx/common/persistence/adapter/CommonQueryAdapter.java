package com.lge.winx.common.persistence.adapter;

import com.lge.winx.common.persistence.entity.ComCode;
import com.lge.winx.common.persistence.entity.ComGroupCode;
import com.lge.winx.common.persistence.port.CommonQueryPort;
import com.lge.winx.common.persistence.repository.ComCodeJpaRepository;
import com.lge.winx.common.persistence.repository.ComGroupCodeJpaRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class CommonQueryAdapter implements CommonQueryPort {

    private final ComCodeJpaRepository comCodeJpaRepository;
    private final ComGroupCodeJpaRepository comGroupCodeJpaRepository;

    @Override
    public List<ComCode> findActiveCodesByGroupCode(String groupCode) {
        return comCodeJpaRepository.findByGroupCodeAndIsActiveTrueOrderBySortOrderAsc(groupCode);
    }

    @Override
    public List<ComGroupCode> findAllActiveGroupCodes() {
        return comGroupCodeJpaRepository.findByIsActiveTrueOrderByGroupCodeAsc();
    }
}
