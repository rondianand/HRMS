package com.thrikaal.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.security.core.GrantedAuthority;

import com.thrikaal.entity.NotificationRecipient;
import com.thrikaal.enums.NotificationStatus;

public interface NotificationRecipientRepository extends JpaRepository<NotificationRecipient, Long> {

	List<NotificationRecipient> findByEmployeeId(String employeeId);

	@Modifying
	@Query("DELETE FROM NotificationRecipient nr WHERE nr.notification.id = :notificationId")
	void deleteByNotificationId(@Param("notificationId") Long notificationId);

	List<NotificationRecipient> findByNotificationId(Long notificationId);

	long countByNotificationId(Long notificationId);

	List<NotificationRecipient> findByEmployeeIdAndStatus(String employeeId, NotificationStatus status);

	Optional<NotificationRecipient> findByEmployeeIdAndNotificationId(String employeeId, Long notificationId);
}