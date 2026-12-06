package borrowbox.model;

/**
 * Thrown when an item cannot be borrowed because it is unavailable or overlaps an existing booking.
 */
public class ItemUnavailableException extends Exception {
    public ItemUnavailableException(String message) {
        super(message);
    }
}
