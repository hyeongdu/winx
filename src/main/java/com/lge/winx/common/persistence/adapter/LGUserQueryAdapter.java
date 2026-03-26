package com.lge.winx.common.persistence.adapter;

import com.lge.winx.common.persistence.entity.LGUser;
import com.lge.winx.common.persistence.port.LGUserQueryPort;
import com.lge.winx.common.persistence.repository.LGUserJpaRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LGUserQueryAdapter implements LGUserQueryPort {

    private final LGUserJpaRepository lgUserJpaRepository;

    @Override
    public Optional<LGUser> findByUserCode(String userCode) {
        if (userCode == null || userCode.isBlank()) {
            return Optional.empty();
        }
        return lgUserJpaRepository.findByUserCode(userCode.trim());
    }
}
