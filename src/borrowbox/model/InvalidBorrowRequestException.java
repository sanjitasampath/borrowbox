package borrowbox.model;

/**
 * Thrown when a borrow request violates rules (self-borrowing, duplicate request, borrowing limit, etc.).
 */
public class InvalidBorrowRequestException extends Exception {
    public InvalidBorrowRequestException(String message) {
        super(message);
    }
}
