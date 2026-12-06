package borrowbox.model;

/**
 * Thrown when a requested student or admin account cannot be located.
 */
public class UserNotFoundException extends Exception {
    public UserNotFoundException(String message) {
        super(message);
    }
}
