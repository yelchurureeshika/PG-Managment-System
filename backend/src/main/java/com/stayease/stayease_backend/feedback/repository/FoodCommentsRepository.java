package com.stayease.stayease_backend.feedback.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.stayease.stayease_backend.feedback.entity.FoodComments;

public interface FoodCommentsRepository extends JpaRepository<FoodComments, Long> {

    List<FoodComments> findByMenu_IdOrderByCreatedAtAsc(Long menuId);

    List<FoodComments> findByParent_Id(Long parentId);
}
