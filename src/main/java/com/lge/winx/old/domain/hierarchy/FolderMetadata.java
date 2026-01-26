package com.lge.winx.old.domain.hierarchy;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "folder_metadata")
@Getter
@Setter
public class FolderMetadata {
    
    @Id
    @Column(name = "id")
    private Long id;
    
    @Column(name = "name", length = 200, nullable = false)
    private String name;
    
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;
    
    @Column(name = "level", nullable = false)
    private Integer level = 1;
    
    @Column(name = "parent_folder_id")
    private Long parentFolderId;
    
    @Column(name = "child_count", nullable = false)
    private Integer childCount = 0;
    
    @Column(name = "total_descendant_count", nullable = false)
    private Integer totalDescendantCount = 0;
    
    @Column(name = "measure_count", nullable = false)
    private Integer measureCount = 0;
    
    @Column(name = "use_yn", nullable = false)
    private Boolean useYn = true;
    
    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;
    
    @Column(name = "last_updated", nullable = false)
    private LocalDateTime lastUpdated;
    
    @PrePersist
    protected void onCreate() {
        lastUpdated = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        lastUpdated = LocalDateTime.now();
    }
}
