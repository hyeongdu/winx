package com.lge.winx.iam.persistence.repository;

import com.lge.winx.iam.persistence.entity.IamUser;
import com.lge.winx.common.persistence.repository.projection.NamePairProjection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IamUserJpaRepository extends JpaRepository<IamUser, String> {

    Optional<IamUser> findFirstBySsoIdOrderByApigwTransferDateDescSfUserIdDesc(String ssoId);

    @Query(value = """
            select
                iu.JOB_TITLE as name,
                (
                    select iu2.JOB_TITLE_ENG
                    from IAM_USER iu2
                    where iu2.JOB_TITLE = iu.JOB_TITLE
                    order by iu2.APIGW_TRANSFER_DATE desc, iu2.SF_USER_ID desc
                    limit 1
                ) as nameEn
            from IAM_USER iu
            where iu.JOB_TITLE is not null
              and trim(iu.JOB_TITLE) <> ''
            group by iu.JOB_TITLE
            """, nativeQuery = true)
    List<NamePairProjection> findLatestJobTitleNamePairs();

    List<IamUser> findByProcFlag(String procFlag);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update IamUser iu set iu.procFlag = :procFlag where iu.sfUserId in :sfUserIds")
    int updateProcFlagBySfUserIds(@Param("sfUserIds") List<String> sfUserIds, @Param("procFlag") String procFlag);
}
