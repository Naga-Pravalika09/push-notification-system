package push_notification_system.integration.fcm;

// Represent a provider failure and its retry policy
public class FcmDeliveryException extends Exception {

    private final String errorCode;
    private final boolean retryable;

    public FcmDeliveryException(
            String errorCode,
            boolean retryable) {

        super(errorCode);

        this.errorCode = errorCode;
        this.retryable = retryable;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public boolean isRetryable() {
        return retryable;
    }
}