package com.lge.winx.common.persistence.repository;

import com.lge.winx.common.persistence.entity.LGUser;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LGUserJpaRepository extends JpaRepository<LGUser, Long> {

    Optional<LGUser> findByUserCode(String userCode);
}
