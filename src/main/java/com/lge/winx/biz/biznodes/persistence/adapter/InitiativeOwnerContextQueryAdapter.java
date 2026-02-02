package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.application.dto.InitiativeOwnerContextDto;
import com.lge.winx.biz.biznodes.persistence.port.InitiativeOwnerContextQueryPort;
import com.lge.winx.biz.biznodes.persistence.query.InitiativeOwnerContextQuerydslRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class InitiativeOwnerContextQueryAdapter implements InitiativeOwnerContextQueryPort {

    private final InitiativeOwnerContextQuerydslRepository initiativeOwnerContextQuerydslRepository;

    @Override
    public Optional<InitiativeOwnerContextDto> findOwnerContextByInitiativeId(Long initiativeId) {
        return initiativeOwnerContextQuerydslRepository.findOwnerContextByInitiativeId(initiativeId);
    }
}