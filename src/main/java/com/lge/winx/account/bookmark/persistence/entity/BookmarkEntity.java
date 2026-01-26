package com.lge.winx.account.bookmark.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "bookmark")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BookmarkEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private String userId;

    @Column(name = "menu_code")
    private String menuCode;

    @Column(name = "reg_id")
    private String regId;

    @Column(name = "reg_dtm")
    private LocalDateTime regDtm;


    public BookmarkEntity(String userId, String menuCode) {
        this.menuCode = menuCode;
        this.userId = userId;
        this.regId = userId;
        this.regDtm = LocalDateTime.now();
    }
}
