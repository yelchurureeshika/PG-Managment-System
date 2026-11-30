package com.stayease.stayease_backend.food.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.stayease.stayease_backend.food.entity.FoodRatings;

@Repository
public interface FoodRatingsRepository extends JpaRepository<FoodRatings, Long> {

    List<FoodRatings> findByMenu_IdOrderByCreatedAtDesc(Long menuId);

    Optional<FoodRatings> findByTenant_IdAndMenu_Id(Long tenantId, Long menuId);
}