package project.group1.commutemate.notification;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import project.group1.commutemate.notification.Notification;
import project.group1.commutemate.web.AuthenticatedController;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    // Newest first, for the "all notifications" page
    List<Notification> findByRecipientEmailIgnoreCaseOrderByCreatedAtDesc(String recipientEmail);

    // Used for the bell-icon badge count on every page (see AuthenticatedController)
    long countByRecipientEmailIgnoreCaseAndReadFalse(String recipientEmail);
}
