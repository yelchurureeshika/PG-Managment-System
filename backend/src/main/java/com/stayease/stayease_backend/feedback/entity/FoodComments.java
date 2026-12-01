package com.stayease.stayease_backend.feedback.entity;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.stayease.stayease_backend.User.Entity.Users;
import com.stayease.stayease_backend.food.entity.FoodMenus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Data;

@Entity
@Table(name = "food_comments")
@Data
public class FoodComments {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Users tenant;

    @ManyToOne
    @JoinColumn(name = "menu_id", nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private FoodMenus menu;

    // null = top-level comment, otherwise the comment being replied to
    @ManyToOne
    @JoinColumn(name = "parent_id")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private FoodComments parent;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String commentText;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @JsonProperty("tenantId")
    public Long getTenantId() {
        return tenant != null ? tenant.getId() : null;
    }

    @JsonProperty("menuId")
    public Long getMenuId() {
        return menu != null ? menu.getId() : null;
    }

    @JsonProperty("parentId")
    public Long getParentId() {
        return parent != null ? parent.getId() : null;
    }

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}