package borrowbox.service;

import borrowbox.model.Enums;
import borrowbox.model.Notifiable;
import borrowbox.model.Notification;
import borrowbox.repository.TransactionRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service handling creation, filtering, and read-tracking of in-app notifications.
 */
public class NotificationService {
    private final TransactionRepository txRepo;

    public NotificationService(TransactionRepository txRepo) {
        this.txRepo = txRepo;
    }

    public Notification send(Notifiable recipient, Enums.NotificationType type,
                             String title, String message, String referenceId) {
        if (recipient == null || !recipient.canReceiveNotification(type)) {
            return null;
        }
        return sendToUserId(recipient.getRecipientId(), type, title, message, referenceId);
    }

    public Notification sendToUserId(String userId, Enums.NotificationType type,
                                     String title, String message, String referenceId) {
        Notification n = new Notification(
                "NTF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                userId, type, title, message, referenceId == null ? "" : referenceId
        );
        txRepo.addNotification(n);
        return n;
    }

    public void sendDailyReminderIfNotSent(String userId, Enums.NotificationType type,
                                           String title, String message, String referenceId) {
        LocalDate today = LocalDate.now();
        boolean alreadySentToday = txRepo.getNotifications().stream().anyMatch(n ->
                userId.equals(n.getUserId())
                        && n.getType() == type
                        && referenceId.equals(n.getReferenceId())
                        && n.getCreatedAt().toLocalDate().equals(today));
        if (!alreadySentToday) {
            sendToUserId(userId, type, title, message, referenceId);
        }
    }

    public List<Notification> getForUser(String userId) {
        return txRepo.getNotifications().stream()
                .filter(n -> userId.equals(n.getUserId()))
                .collect(Collectors.toList());
    }

    public long getUnreadCount(String userId) {
        return txRepo.getNotifications().stream()
                .filter(n -> userId.equals(n.getUserId()) && !n.isRead())
                .count();
    }

    public void markAsRead(String notificationId) {
        for (Notification n : txRepo.getNotifications()) {
            if (n.getId().equals(notificationId)) {
                n.setRead(true);
            }
        }
        txRepo.saveNotifications();
    }

    public void markAllAsRead(String userId) {
        boolean changed = false;
        for (Notification n : txRepo.getNotifications()) {
            if (userId.equals(n.getUserId()) && !n.isRead()) {
                n.setRead(true);
                changed = true;
            }
        }
        if (changed) {
            txRepo.saveNotifications();
        }
    }
}
