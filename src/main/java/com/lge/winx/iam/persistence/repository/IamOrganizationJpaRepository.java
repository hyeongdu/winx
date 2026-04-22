package com.lge.winx.iam.persistence.repository;

import com.lge.winx.iam.persistence.entity.IamOrganization;
import com.lge.winx.common.persistence.repository.projection.NamePairProjection;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface IamOrganizationJpaRepository extends JpaRepository<IamOrganization, String> {

    Optional<IamOrganization> findFirstByOrganizationIdOrderByApigwTransferDateDescOrganizationIdDesc(String organizationId);

    @Query(value = """
            select
                io.ORGANIZATION_NAME as name,
                (
                    select io2.ORGANIZATION_NAME_ENG
                    from IAM_ORGANIZATION io2
                    where io2.ORGANIZATION_NAME = io.ORGANIZATION_NAME
                    order by io2.APIGW_TRANSFER_DATE desc, io2.ORGANIZATION_ID desc
                    limit 1
                ) as nameEn
            from IAM_ORGANIZATION io
            where io.ORGANIZATION_NAME is not null
              and trim(io.ORGANIZATION_NAME) <> ''
            group by io.ORGANIZATION_NAME
            """, nativeQuery = true)
    List<NamePairProjection> findLatestDepartmentNamePairs();

    @Query(value = """
            select
                io.SUBSIDIARY as name,
                io.SUBSIDIARY as nameEn
            from IAM_ORGANIZATION io
            where io.SUBSIDIARY is not null
              and trim(io.SUBSIDIARY) <> ''
            group by io.SUBSIDIARY
            """, nativeQuery = true)
    List<NamePairProjection> findLatestSubsidiaryNamePairs();

    List<IamOrganization> findByOrganizationIdIn(Collection<String> organizationIds);
}
