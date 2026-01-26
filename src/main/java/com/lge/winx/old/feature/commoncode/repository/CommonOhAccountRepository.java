package com.lge.winx.old.feature.commoncode.repository;

import com.lge.winx.old.domain.common.CommonOhAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CommonOhAccountRepository extends JpaRepository<CommonOhAccount, Integer> {
}
