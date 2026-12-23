package edu.sst.homerepairservicehub.exception;

/**
 * Thrown when the service layer finds an invalid value (for example a blank search tag). Mapped to 400.
 * field names the offending input so the error response can point at it.
 */
public class InvalidRequestException extends RuntimeException {

    private final String field;
    private final String reason;

    public InvalidRequestException(String field, String reason) {
        super(field + " " + reason);
        this.field = field;
        this.reason = reason;
    }

    public String getField() {
        return field;
    }

    public String getReason() {
        return reason;
    }
}
