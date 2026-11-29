package com.stayease.stayease_backend.bed.repository;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.stayease.stayease_backend.bed.entity.Bed;

public interface  BedRepository extends JpaRepository<Bed, Long>{
     List<Bed> findByRoom_RoomId(Long roomId);

    boolean existsByRoom_RoomIdAndBedNumber(Long roomId, String bedNumber);

    long countByRoom_RoomId(Long roomId);

    List<Bed> findByStatus(String status);
}
