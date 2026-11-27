package com.stayease.stayease_backend.device_token.Repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.stayease.stayease_backend.device_token.Entity.DeviceTokens;


public interface DeviceTokenRepository extends JpaRepository<DeviceTokens, Long> {

}
