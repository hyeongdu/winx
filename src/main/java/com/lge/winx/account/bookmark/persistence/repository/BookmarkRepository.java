package com.lge.winx.account.bookmark.persistence.repository;

import com.lge.winx.account.bookmark.persistence.entity.BookmarkEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface BookmarkRepository extends JpaRepository<BookmarkEntity, Long> {

    @Query("select b.id from BookmarkEntity b where b.userId = :userId and b.menuCode = :menuCode")
    Optional<Long> findIdByUserIdAndMenuCode(@Param("userId") String userId, @Param("menuCode") String menuCode);

}
