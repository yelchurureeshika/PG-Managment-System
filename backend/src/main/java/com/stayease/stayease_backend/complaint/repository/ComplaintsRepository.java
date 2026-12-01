package com.stayease.stayease_backend.complaint.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.stayease.stayease_backend.complaint.entity.Complaints;

public interface ComplaintsRepository extends JpaRepository<Complaints, Long> {

    List<Complaints> findByTenant_IdOrderByCreatedAtDesc(Long tenantId);

    List<Complaints> findByAssignedTo_IdOrderByCreatedAtDesc(Long assignedToId);

    List<Complaints> findByComplaintStatusIn(Collection<String> statuses);

    List<Complaints> findByComplaintStatusNotOrderByCreatedAtDesc(String status);

    // unresolved complaints that already have an escalation-to-admin history row
    @Query("""
            SELECT c FROM Complaints c
            WHERE c.complaintStatus NOT IN ('RESOLVED', 'CLOSED')
              AND EXISTS (SELECT 1 FROM ComplaintUpdates u
                          WHERE u.complaint.id = c.id
                            AND u.updateMessage LIKE CONCAT(:marker, '%'))
            ORDER BY c.createdAt DESC
            """)
    List<Complaints> findEscalated(@Param("marker") String marker);
}