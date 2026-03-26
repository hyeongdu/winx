package com.lge.winx.common.persistence.repository;

import com.lge.winx.common.persistence.entity.IamUser;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IamUserJpaRepository extends JpaRepository<IamUser, String> {

    Optional<IamUser> findFirstBySsoIdOrderByApigwTransferDateDescSfUserIdDesc(String ssoId);
}
