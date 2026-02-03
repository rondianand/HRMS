package com.thrikaal.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.thrikaal.entity.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

}
