package com.stayease.stayease_backend.properties.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.stayease.stayease_backend.properties.entity.Properties;

@Repository
public interface PropertiesRepository extends JpaRepository<Properties, Long>{

    public List<Properties> findByOwner_Id(Long ownerId);

    public List<Properties> findByCityIgnoreCase(String city);

}
