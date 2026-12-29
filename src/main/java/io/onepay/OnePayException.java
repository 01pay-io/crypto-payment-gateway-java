package io.onepay;

/** An error of the API ({@code status > 0}) or of a local check (0). Unchecked. */
public final class OnePayException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final int status;
    private final String code;

    public OnePayException(String message) { this(message, 0, null, null); }

    public OnePayException(String message, int status, String code, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.code = code;
    }

    /** HTTP status, or 0 when the request never got an answer. */
    public int status() { return status; }

    /** Short machine-readable code such as {@code too_small}, or null. */
    public String code() { return code; }
}
