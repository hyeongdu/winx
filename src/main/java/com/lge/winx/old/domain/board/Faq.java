package com.lge.winx.old.domain.board;

import com.lge.winx.old.domain.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "faqs")
@Getter
@Setter
public class Faq {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    
    @Column(name = "question", length = 500, nullable = false)
    private String question;
    
    @Column(name = "answer", columnDefinition = "TEXT", nullable = false)
    private String answer;
    
    @Column(name = "category", length = 100)
    private String category;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;
    
    @Column(name = "view_count", nullable = false)
    private Integer viewCount = 0;
    
    @Column(name = "registered_date", nullable = false, updatable = false)
    private LocalDateTime registeredDate;
    
    @Column(name = "modified_date")
    private LocalDateTime modifiedDate;
    
    @PrePersist
    protected void onCreate() {
        registeredDate = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        modifiedDate = LocalDateTime.now();
    }
}

