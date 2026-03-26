package com.lge.winx.common.persistence.adapter;

import com.lge.winx.common.persistence.entity.LGUser;
import com.lge.winx.common.persistence.port.LGUserCommandPort;
import com.lge.winx.common.persistence.repository.LGUserJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LGUserCommandAdapter implements LGUserCommandPort {

    private final LGUserJpaRepository lgUserJpaRepository;

    @Override
    public LGUser save(LGUser entity) {
        return lgUserJpaRepository.save(entity);
    }
}
