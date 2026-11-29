package com.stayease.stayease_backend.properties.controller;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.stayease.stayease_backend.properties.entity.Properties;
import com.stayease.stayease_backend.properties.service.PropertiesService;
@RestController

@RequestMapping("/api/properties")
@CrossOrigin("*")
public class PropertiesController {


    @Autowired
    private PropertiesService propertiesService;

    @PostMapping
    public Properties saveProperty(@RequestBody Properties property) {
        return propertiesService.saveProperty(property);
    }

    @GetMapping
    public List<Properties> getAllProperties() {
        return propertiesService.getAllProperties();
    }

    @GetMapping("/{id}")
    public Properties getPropertyById(@PathVariable Long id) {
        return propertiesService.getPropertyById(id);
    }

    @GetMapping("/owner/{ownerId}")
    public List<Properties> getPropertiesByOwner(@PathVariable Long ownerId) {
        return propertiesService.getPropertiesByOwner(ownerId);
    }

    @GetMapping("/search")
    public List<Properties> searchProperties(@RequestParam String city) {
        return propertiesService.searchProperties(city);
    }

    @PutMapping("/{id}")
    public Properties updateProperty(@PathVariable Long id, @RequestBody Properties property) {
        return propertiesService.updateProperty(id, property);
    }

    @DeleteMapping("/{id}")
    public String deleteProperty(@PathVariable Long id) {
        return propertiesService.deleteProperty(id);
    }

}

