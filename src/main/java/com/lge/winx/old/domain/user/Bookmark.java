package com.lge.winx.old.domain.user;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "bookmarks")
@Getter @Setter
public class Bookmark {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "bookmark_id") // 프론트엔드 ID (tab-menuId)
    private String bookmarkId;

    @Column(name = "name")
    private String name;

    @Column(name = "tab")
    private String tab;

    @Column(name = "path")
    private String path;
}

