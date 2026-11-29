package com.stayease.stayease_backend.properties.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.stayease.stayease_backend.User.Entity.Users;
import com.stayease.stayease_backend.User.Repository.UserRepository;
import com.stayease.stayease_backend.properties.entity.Properties;
import com.stayease.stayease_backend.properties.repository.PropertiesRepository;

@Service
public class PropertiesService {

    @Autowired
    private PropertiesRepository propertiesRepository;

    @Autowired
    private UserRepository userRepository;

    // Create property
    public Properties saveProperty(Properties property) {
        if (property.getOwner() == null || property.getOwner().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Owner id is required");
        }
        Users owner = userRepository.findById(property.getOwner().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found"));
        property.setOwner(owner);
        return propertiesRepository.save(property);
    }

    public List<Properties> getAllProperties() {
        return propertiesRepository.findAll();
    }

    public Properties getPropertyById(Long id) {
        return propertiesRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));
    }

    public List<Properties> getPropertiesByOwner(Long ownerId) {
        return propertiesRepository.findByOwner_Id(ownerId);
    }

    public List<Properties> searchProperties(String city) {
        return propertiesRepository.findByCityIgnoreCase(city);
    }

    public Properties updateProperty(Long id, Properties updated) {
        Properties existing = getPropertyById(id);

        existing.setPropertyName(updated.getPropertyName());
        existing.setDescription(updated.getDescription());
        existing.setPropertyType(updated.getPropertyType());
        existing.setGenderPreference(updated.getGenderPreference());
        existing.setAddress(updated.getAddress());
        existing.setArea(updated.getArea());
        existing.setCity(updated.getCity());
        existing.setState(updated.getState());
        existing.setPincode(updated.getPincode());
        existing.setLatitude(updated.getLatitude());
        existing.setLongitude(updated.getLongitude());
        existing.setContactPhone(updated.getContactPhone());
        existing.setAmenities(updated.getAmenities());
        if (updated.getIsActive() != null) {
            existing.setIsActive(updated.getIsActive());
        }
        return propertiesRepository.save(existing);
    }

    // Soft delete (deactivate)
    public String deleteProperty(Long id) {
        Properties existing = getPropertyById(id);
        existing.setIsActive(false);
        propertiesRepository.save(existing);
        return "Property deactivated successfully";
    }
}