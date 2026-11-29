package com.stayease.stayease_backend.room.service;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.stayease.stayease_backend.properties.entity.Properties;
import com.stayease.stayease_backend.properties.repository.PropertiesRepository;
import com.stayease.stayease_backend.room.entity.Room;
import com.stayease.stayease_backend.room.repository.RoomRepository;

@Service
public class RoomService {
      @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private PropertiesRepository propertiesRepository;
      public Room saveRoom(Room room) {
        if (room.getProperty() == null || room.getProperty().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Property id is required");
        }
        if (room.getRoomNumber() == null || room.getRoomNumber().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Room number is required");
        }
        if (room.getCapacity() != null && room.getCapacity() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Capacity must be greater than 0");
        }

        Properties property = propertiesRepository.findById(room.getProperty().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));

        if (roomRepository.existsByProperty_IdAndRoomNumber(property.getId(), room.getRoomNumber())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Room number already exists in this property");
        }

        room.setProperty(property);
        return roomRepository.save(room);
    }

    public List<Room> getAllRooms() {
        return roomRepository.findAll();
    }

    public Room getRoomById(Long roomId) {
        return roomRepository.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));
    }

    public List<Room> getRoomsByProperty(Long propertyId) {
        return roomRepository.findByProperty_Id(propertyId);
    }

    public Room updateRoom(Long roomId, Room updated) {
        Room existing = getRoomById(roomId);

        if (updated.getRoomNumber() != null
                && !updated.getRoomNumber().equals(existing.getRoomNumber())
                && roomRepository.existsByProperty_IdAndRoomNumber(
                        existing.getProperty().getId(), updated.getRoomNumber())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Room number already exists in this property");
        }
        if (updated.getCapacity() != null && updated.getCapacity() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Capacity must be greater than 0");
        }

        if (updated.getRoomNumber() != null) {
            existing.setRoomNumber(updated.getRoomNumber());
        }
        existing.setFloorNumber(updated.getFloorNumber());
        existing.setRoomType(updated.getRoomType());
        existing.setCapacity(updated.getCapacity());
        existing.setDescription(updated.getDescription());
        if (updated.getIsActive() != null) {
            existing.setIsActive(updated.getIsActive());
        }
        return roomRepository.save(existing);
    }

    // Soft delete (deactivate)
    public String deleteRoom(Long roomId) {
        Room existing = getRoomById(roomId);
        existing.setIsActive(false);
        roomRepository.save(existing);
        return "Room deactivated successfully";
    }

}
