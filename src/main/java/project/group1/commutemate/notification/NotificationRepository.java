package project.group1.commutemate.notification;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import project.group1.commutemate.notification.Notification;
import project.group1.commutemate.web.AuthenticatedController;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    // Newest first, for the "all notifications" page
    List<Notification> findByRecipientEmailIgnoreCaseOrderByCreatedAtDesc(String recipientEmail);

    // Used for the bell-icon badge count on every page (see AuthenticatedController)
    long countByRecipientEmailIgnoreCaseAndReadFalse(String recipientEmail);

    @Modifying
    @Query("update Notification n set n.recipientEmail = :newEmail where lower(n.recipientEmail) = lower(:oldEmail)")
    int updateRecipientEmail(@Param("oldEmail") String oldEmail, @Param("newEmail") String newEmail);

    void deleteByRecipientEmailIgnoreCase(String recipientEmail);
}
