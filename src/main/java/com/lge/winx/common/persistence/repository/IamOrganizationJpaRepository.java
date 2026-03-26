package com.lge.winx.common.persistence.repository;

import com.lge.winx.common.persistence.entity.IamOrganization;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IamOrganizationJpaRepository extends JpaRepository<IamOrganization, String> {
}
