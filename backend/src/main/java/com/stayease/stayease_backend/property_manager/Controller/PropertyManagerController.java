package com.stayease.stayease_backend.property_manager.Controller;


import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import com.stayease.stayease_backend.property_manager.Entity.PropertyManagers;
import com.stayease.stayease_backend.property_manager.Service.PropertyManagerService;



@RestController
@RequestMapping("/api/property-managers")
public class PropertyManagerController {

    @Autowired
    private PropertyManagerService propertyManagerService;

    // Save property manager
    @PostMapping
    public PropertyManagers savePropertyManager(@RequestBody PropertyManagers manager) {
        return propertyManagerService.savePropertyManager(manager);
    }

    // Get all property managers
    @GetMapping
    public List<PropertyManagers> getAllPropertyManagers() {
        return propertyManagerService.getAllPropertyManagers();
    }

    // Get property manager by ID
    @GetMapping("/{id}")
    public Optional<PropertyManagers> getPropertyManagerById(
            @PathVariable Long id) {
        return propertyManagerService.getPropertyManagerById(id);
    }

    // Update property manager
    @PutMapping("/{id}")
    public PropertyManagers updatePropertyManager(@PathVariable Long id, @RequestBody PropertyManagers manager) {
        return propertyManagerService.updatePropertyManager(id, manager);
    }

    // Delete property manager
    @DeleteMapping("/{id}")
    public String deletePropertyManager(@PathVariable Long id) {
        return propertyManagerService.deletePropertyManager(id);
    }
}
