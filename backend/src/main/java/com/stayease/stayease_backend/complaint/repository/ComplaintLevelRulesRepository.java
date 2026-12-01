package com.stayease.stayease_backend.complaint.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.stayease.stayease_backend.complaint.entity.ComplaintLevelRules;

public interface ComplaintLevelRulesRepository extends JpaRepository<ComplaintLevelRules, Long> {

    Optional<ComplaintLevelRules> findByLevel(String level);

    boolean existsByLevel(String level);
}