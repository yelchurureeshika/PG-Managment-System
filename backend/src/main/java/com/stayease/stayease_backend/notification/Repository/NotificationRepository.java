package com.stayease.stayease_backend.notification.Repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.stayease.stayease_backend.notification.Entity.Notifications;


public interface NotificationRepository extends JpaRepository<Notifications, Long> {

}

