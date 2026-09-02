package project.group1.commutemate.notification;

import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


/**
 * Creates and reads in-app notifications. Deliberately separate
 * from RideCoordinationService — that class already handles the request
 * lifecycle's business rules, and mixing "send a notification" into it
 * would blur what each class is responsible for. Controllers call both:
 * the coordination service to make the change, then this service to
 * announce it (see RideRequestController).
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public void notify(String recipientEmail, String message, Long relatedRideId) {
        if (recipientEmail == null || recipientEmail.isBlank()) {
            return; // nothing to notify — fail quietly, this is a side effect, not core logic
        }
        try {
            // Repository transaction is intentionally the boundary here. saveAndFlush
            // makes any DB failure happen inside this try/catch instead of later during
            // transaction commit after a successful ride action has already completed.
            notificationRepository.saveAndFlush(
                    new Notification(recipientEmail.trim().toLowerCase(), message, relatedRideId));
        } catch (DataAccessException ex) {
            log.warn("Could not persist in-app notification for ride {}", relatedRideId, ex);
        }
    }

    public List<Notification> findForUser(String email) {
        if (email == null || email.isBlank()) {
            return List.of();
        }
        return notificationRepository.findByRecipientEmailIgnoreCaseOrderByCreatedAtDesc(email);
    }

    public long unreadCountFor(String email) {
        if (email == null || email.isBlank()) {
            return 0;
        }
        return notificationRepository.countByRecipientEmailIgnoreCaseAndReadFalse(email);
    }

    // Marks every one of this member's notifications as read — simpler than
    // per-notification read state for a v1, and matches how most students'
    // familiar apps behave when you open the notification list.
    @Transactional
    public void markAllRead(String email) {
        List<Notification> unread = findForUser(email).stream()
                .filter(n -> !n.isRead())
                .toList();
        for (Notification notification : unread) {
            notification.setRead(true);
        }
        notificationRepository.saveAll(unread);
    }

    // Marks one notification read; verifies ownership first.
    @Transactional
    public Optional<Notification> markRead(Long notificationId, String ownerEmail) {
        if (notificationId == null || ownerEmail == null || ownerEmail.isBlank()) {
            return Optional.empty();
        }
        Optional<Notification> found = notificationRepository.findById(notificationId)
                .filter(n -> n.getRecipientEmail().equalsIgnoreCase(ownerEmail));
        found.ifPresent(n -> {
            n.setRead(true);
            notificationRepository.save(n);
        });
        return found;
    }
}
