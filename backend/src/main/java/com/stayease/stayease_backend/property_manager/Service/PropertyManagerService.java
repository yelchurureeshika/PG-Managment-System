package com.stayease.stayease_backend.property_manager.Service;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.stayease.stayease_backend.User.Repository.UserRepository;
import com.stayease.stayease_backend.property_manager.Entity.PropertyManagers;
import com.stayease.stayease_backend.property_manager.Repository.PropertyManagerRepository;

import java.util.List;
import java.util.Optional;

@Service
public class PropertyManagerService {

    @Autowired
    private PropertyManagerRepository propertyManagerRepository;

    @Autowired
    private UserRepository userRepository;

    // Save property manager
    public PropertyManagers savePropertyManager(PropertyManagers manager) {

        Long userId = manager.getManager().getId();

        return userRepository.findById(userId).map(user -> {
            manager.setManager(user);
            return propertyManagerRepository.save(manager);
        }).orElse(null);
    }

    // Get all property managers
    public List<PropertyManagers> getAllPropertyManagers() {
        return propertyManagerRepository.findAll();
    }

    // Get property manager by ID
    public Optional<PropertyManagers> getPropertyManagerById(Long id) {
        return propertyManagerRepository.findById(id);
    }

    // Update property manager
    public PropertyManagers updatePropertyManager(Long id, PropertyManagers updatedManager) {

        return propertyManagerRepository.findById(id).map(existing -> {

            existing.setPropertyId(updatedManager.getPropertyId());

            Long userId = updatedManager.getManager().getId();

            return userRepository.findById(userId).map(user -> {
                existing.setManager(user);
                return propertyManagerRepository.save(existing);
            }).orElse(null);

        }).orElse(null);
    }

    // Delete property manager
    public String deletePropertyManager(Long id) {

        if (propertyManagerRepository.existsById(id)) {
            propertyManagerRepository.deleteById(id);
            return "Property manager deleted successfully";
        }

        return "Property manager not found";
    }
}
