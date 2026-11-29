package com.stayease.stayease_backend.room.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.stayease.stayease_backend.room.entity.Room;
import com.stayease.stayease_backend.room.service.RoomService;

@RestController
@RequestMapping("/api")
@CrossOrigin("*")
public class RoomController {
     @Autowired
    private RoomService roomService;

    @PostMapping("/rooms")                                                                                                                                                                                                                                                                                                                                           
    public Room saveRoom(@RequestBody Room room) {
        return roomService.saveRoom(room);
    }

    @GetMapping("/rooms")
    public List<Room> getAllRooms() {
        return roomService.getAllRooms();
    }

    @GetMapping("/rooms/{roomId}")
    public Room getRoomById(@PathVariable Long roomId) {
        return roomService.getRoomById(roomId);
    }

    @GetMapping("/properties/{propertyId}/rooms")
    public List<Room> getRoomsByProperty(@PathVariable Long propertyId) {
        return roomService.getRoomsByProperty(propertyId);
    }

    @PutMapping("/rooms/{roomId}")
    public Room updateRoom(@PathVariable Long roomId, @RequestBody Room room) {
        return roomService.updateRoom(roomId, room);
    }

    @DeleteMapping("/rooms/{roomId}")
    public String deleteRoom(@PathVariable Long roomId) {
        return roomService.deleteRoom(roomId);
    }

}
