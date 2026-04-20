package com.lge.winx.iam.persistence.adapter;

import com.lge.winx.iam.persistence.entity.LGUser;
import com.lge.winx.iam.persistence.port.LGUserCommandPort;
import com.lge.winx.iam.persistence.repository.LGUserJpaRepository;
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
