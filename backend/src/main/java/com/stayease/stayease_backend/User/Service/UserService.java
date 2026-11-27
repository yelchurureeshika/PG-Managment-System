package com.stayease.stayease_backend.User.Service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.stayease.stayease_backend.User.Entity.Users;
import com.stayease.stayease_backend.User.Repository.UserRepository;

import java.util.List;

@Service
public class UserService {
    @Autowired 
    private UserRepository userRepository;

    // Register
    public Users registerUser(Users user) {
        return userRepository.save(user);
    }

    // Get all users
    public List<Users> getAllUsers() {
        return userRepository.findAll();
    }

    // Get user by ID
    public Users getUserById(Long id) {
        return userRepository.findById(id).orElse(null);
    }

    // Update user
    public Users updateUser(Long id, Users user) {

        Users existingUser = userRepository.findById(id).orElse(null);

        if (existingUser != null) {
            existingUser.setFullName(user.getFullName());
            existingUser.setEmail(user.getEmail());
            existingUser.setPhone(user.getPhone());
            existingUser.setPassword(user.getPassword());
            existingUser.setRole(user.getRole());
            existingUser.setGender(user.getGender());
            existingUser.setIsActive(user.getIsActive());
            existingUser.setDob(user.getDob());
            existingUser.setOccupation(user.getOccupation());
            existingUser.setOrganization(user.getOrganization());
            existingUser.setPermanentAddress(user.getPermanentAddress());
            existingUser.setEmergencyName(user.getEmergencyName());
            existingUser.setEmergencyPhone(user.getEmergencyPhone());
            existingUser.setEmergencyRelation(user.getEmergencyRelation());

            return userRepository.save(existingUser);
        }

        return null;
    }

    // Delete user
    public String deleteUser(Long id) {

        Users user = userRepository.findById(id).orElse(null);

        if (user != null) {
            userRepository.delete(user);
            return "User deleted successfully";
        }

        return "User not found";
    }
}