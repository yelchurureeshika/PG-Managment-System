package com.stayease.stayease_backend.food.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.stayease.stayease_backend.properties.entity.Properties;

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
import jakarta.persistence.UniqueConstraint;
import lombok.Data;

@Entity
@Table(name = "food_menus", uniqueConstraints = @UniqueConstraint(columnNames = { "property_id", "food_date",
        "meal_type" }))
@Data
public class FoodMenus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "property_id", nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Properties property;

    @Column(name = "food_date", nullable = false)
    private LocalDate foodDate;

    // BREAKFAST / LUNCH / SNACKS / DINNER
    @Column(name = "meal_type", nullable = false, length = 30)
    private String mealType;

    @Column(name = "food_items", nullable = false, columnDefinition = "TEXT")
    private String foodItems;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @JsonProperty("propertyId")
    public Long getPropertyId() {
        return property != null ? property.getId() : null;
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