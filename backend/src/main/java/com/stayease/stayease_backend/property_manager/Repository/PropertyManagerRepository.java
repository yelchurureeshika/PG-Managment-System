package com.stayease.stayease_backend.property_manager.Repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.stayease.stayease_backend.property_manager.Entity.PropertyManagers;

public interface PropertyManagerRepository
        extends JpaRepository<PropertyManagers, Long> {

}

