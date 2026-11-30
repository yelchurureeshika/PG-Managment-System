package com.stayease.stayease_backend.food.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.stayease.stayease_backend.food.entity.FoodMenus;

@Repository
public interface FoodMenusRepository extends JpaRepository<FoodMenus, Long> {

    List<FoodMenus> findByProperty_IdOrderByFoodDateAscIdAsc(Long propertyId);

    List<FoodMenus> findByProperty_IdAndFoodDateBetweenOrderByFoodDateAscIdAsc(Long propertyId, LocalDate from,
            LocalDate to);

    boolean existsByProperty_IdAndFoodDateAndMealType(Long propertyId, LocalDate foodDate, String mealType);
}