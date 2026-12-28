package push_notification_system.exception;

// Raised when a unique resource already exists
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}