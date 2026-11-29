package com.stayease.stayease_backend.room.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.stayease.stayease_backend.room.entity.Room;

public interface RoomRepository extends JpaRepository<Room, Long> {
     List<Room> findByPropertyId(Long propertyId);

    boolean existsByPropertyIdAndRoomNumber(Long propertyId, String roomNumber);
}
