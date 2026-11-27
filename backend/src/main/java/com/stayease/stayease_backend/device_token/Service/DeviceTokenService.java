package com.stayease.stayease_backend.device_token.Service;



import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.stayease.stayease_backend.User.Entity.Users;
import com.stayease.stayease_backend.User.Repository.UserRepository;
import com.stayease.stayease_backend.device_token.Entity.DeviceTokens;
import com.stayease.stayease_backend.device_token.Repository.DeviceTokenRepository;

import java.util.List;

@Service
public class DeviceTokenService {

    @Autowired
    public DeviceTokenRepository deviceTokenRepository;

    @Autowired
public UserRepository userRepository;
    // Save device token
    public DeviceTokens saveDeviceToken(DeviceTokens deviceToken) {

    Long userId = deviceToken.getUser().getId();

    Users user = userRepository.findById(userId).orElse(null);

    if (user != null) {
        deviceToken.setUser(user);
        return deviceTokenRepository.save(deviceToken);
    }

    return null;
}

    // Get all device tokens
    public List<DeviceTokens> getAllDeviceTokens() {
        return deviceTokenRepository.findAll();
    }

    // Get device token by ID
    public DeviceTokens getDeviceTokenById(Long id) {
        return deviceTokenRepository.findById(id).orElse(null);
    }

    // Update device token
    
public DeviceTokens updateDeviceToken(Long id, DeviceTokens deviceToken) {

    DeviceTokens existingToken = deviceTokenRepository.findById(id).orElse(null);

    if (existingToken != null) {

        Long userId = deviceToken.getUser().getId();

        Users user = userRepository.findById(userId).orElse(null);

        if (user != null) {
            existingToken.setUser(user);
            existingToken.setFcmToken(deviceToken.getFcmToken());

            return deviceTokenRepository.save(existingToken);
        }
    }

    return null;
}


    // Delete device token
    public String deleteDeviceToken(Long id) {

        DeviceTokens token = deviceTokenRepository.findById(id).orElse(null);

        if (token != null) {
            deviceTokenRepository.delete(token);
            return "Device token deleted successfully";
        }

        return "Device token not found";
    }
}
