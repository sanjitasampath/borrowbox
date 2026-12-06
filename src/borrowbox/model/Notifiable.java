package borrowbox.model;

/**
 * Contract for entities capable of receiving in-app notifications.
 */
public interface Notifiable {
    String getRecipientId();
    String getDisplayName();
    boolean canReceiveNotification(Enums.NotificationType type);
}
