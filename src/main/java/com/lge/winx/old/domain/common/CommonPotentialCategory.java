package com.lge.winx.old.domain.common;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "common_potential_account")
@Getter
@Setter
public class CommonPotentialCategory {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_category_id")
    private CommonPotentialCategory parentCategory;
    
    @OneToMany(mappedBy = "parentCategory", cascade = CascadeType.ALL)
    private List<CommonPotentialCategory> childCategories = new ArrayList<>();
    
    @Column(name = "category_code", length = 50, unique = true, nullable = false)
    private String categoryCode;
    
    @Column(name = "category_name", length = 200, nullable = false)
    private String categoryName;
    
    @Column(name = "category_name_en", length = 200)
    private String categoryNameEn;
    
    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;
    
    @Column(name = "use_yn", nullable = false)
    private Boolean useYn = true;
    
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

