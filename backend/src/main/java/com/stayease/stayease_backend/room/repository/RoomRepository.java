package com.stayease.stayease_backend.room.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.stayease.stayease_backend.room.entity.Room;

public interface RoomRepository extends JpaRepository<Room, Long> {
     List<Room> findByProperty_Id(Long propertyId);

    boolean existsByProperty_IdAndRoomNumber(Long propertyId, String roomNumber);
}
