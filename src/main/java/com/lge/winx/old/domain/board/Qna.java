package com.lge.winx.old.domain.board;

import com.lge.winx.old.domain.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "qnas")
@Getter
@Setter
public class Qna {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    
    @Column(name = "title", length = 200, nullable = false)
    private String title;
    
    @Column(name = "question", columnDefinition = "TEXT", nullable = false)
    private String question;
    
    @Column(name = "answer", columnDefinition = "TEXT")
    private String answer;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "questioner_id", nullable = false)
    private User questioner;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "answerer_id")
    private User answerer;
    
    @Column(name = "category", length = 100)
    private String category;
    
    @Column(name = "status", length = 50, nullable = false)
    private String status = "PENDING";
    
    @Column(name = "view_count", nullable = false)
    private Integer viewCount = 0;
    
    @Column(name = "registered_date", nullable = false, updatable = false)
    private LocalDateTime registeredDate;
    
    @Column(name = "modified_date")
    private LocalDateTime modifiedDate;
    
    @Column(name = "answered_date")
    private LocalDateTime answeredDate;
    
    @PrePersist
    protected void onCreate() {
        registeredDate = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        modifiedDate = LocalDateTime.now();
        if (answer != null && !answer.isEmpty() && answeredDate == null) {
            answeredDate = LocalDateTime.now();
            status = "ANSWERED";
        }
    }
}

