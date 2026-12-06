package borrowbox.model;

/**
 * Thrown when requested borrow or return dates are invalid or violate maximum duration.
 */
public class ReturnDateException extends Exception {
    public ReturnDateException(String message) {
        super(message);
    }
}
