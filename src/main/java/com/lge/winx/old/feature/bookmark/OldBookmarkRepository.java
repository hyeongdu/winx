package com.lge.winx.old.feature.bookmark;

import com.lge.winx.old.domain.user.Bookmark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OldBookmarkRepository extends JpaRepository<Bookmark, Long> {
    List<Bookmark> findByUserId(String userId);

    void deleteByUserId(String userId);
}
