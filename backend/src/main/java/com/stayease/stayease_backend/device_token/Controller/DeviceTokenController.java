package com.stayease.stayease_backend.device_token.Controller;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import com.stayease.stayease_backend.device_token.Entity.DeviceTokens;
import com.stayease.stayease_backend.device_token.Service.DeviceTokenService;

import java.util.List;

@RestController
@RequestMapping("/api/device-tokens")
public class DeviceTokenController {

    @Autowired
    private DeviceTokenService deviceTokenService;

    // Save device token
    @PostMapping
    public DeviceTokens saveDeviceToken(@RequestBody DeviceTokens deviceToken) {
        return deviceTokenService.saveDeviceToken(deviceToken);
    }

    // Get all device tokens
    @GetMapping
    public List<DeviceTokens> getAllDeviceTokens() {
        return deviceTokenService.getAllDeviceTokens();
    }

    // Get token by ID
    @GetMapping("/{id}")
    public DeviceTokens getDeviceTokenById(@PathVariable Long id) {
        return deviceTokenService.getDeviceTokenById(id);
    }

    // Update device token
    @PutMapping("/{id}")
    public DeviceTokens updateDeviceToken(
            @PathVariable Long id,
            @RequestBody DeviceTokens deviceToken) {
        return deviceTokenService.updateDeviceToken(id, deviceToken);
    }

    // Delete device token
    @DeleteMapping("/{id}")
    public String deleteDeviceToken(@PathVariable Long id) {
        return deviceTokenService.deleteDeviceToken(id);
    }
}
