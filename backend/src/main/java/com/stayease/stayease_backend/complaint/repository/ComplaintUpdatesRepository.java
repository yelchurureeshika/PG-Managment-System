package com.stayease.stayease_backend.complaint.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.stayease.stayease_backend.complaint.entity.ComplaintUpdates;

public interface ComplaintUpdatesRepository extends JpaRepository<ComplaintUpdates, Long> {

    List<ComplaintUpdates> findByComplaint_IdOrderByCreatedAtAsc(Long complaintId);

    // used by the scheduler to avoid sending the same reminder/escalation twice
    boolean existsByComplaint_IdAndUpdateMessageStartingWith(Long complaintId, String prefix);

    Optional<ComplaintUpdates> findFirstByComplaint_IdAndUpdateMessageStartingWithOrderByCreatedAtDesc(
            Long complaintId, String prefix);
}