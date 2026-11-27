package com.stayease.stayease_backend.User.Repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.stayease.stayease_backend.User.Entity.Users;

public interface UserRepository extends JpaRepository<Users,Long>{

}
