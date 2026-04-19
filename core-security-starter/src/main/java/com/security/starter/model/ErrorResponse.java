package com.security.starter.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;

/**
 * Unified error response envelope returned by all security-related exceptions.
 * Kept in the starter so every consumer gets the same wire format automatically.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

    private final int status;
    private final String error;
    private final String message;
    private final String path;
    private final Instant timestamp;

    private ErrorResponse(Builder b) {
        this.status    = b.status;
        this.error     = b.error;
        this.message   = b.message;
        this.path      = b.path;
        this.timestamp = b.timestamp != null ? b.timestamp : Instant.now();
    }

    public int getStatus()         { return status; }
    public String getError()       { return error; }
    public String getMessage()     { return message; }
    public String getPath()        { return path; }
    public Instant getTimestamp()  { return timestamp; }

    // ---------- builder ----------

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private int     status;
        private String  error;
        private String  message;
        private String  path;
        private Instant timestamp;

        public Builder status(int status)         { this.status = status;       return this; }
        public Builder error(String error)        { this.error = error;         return this; }
        public Builder message(String message)    { this.message = message;     return this; }
        public Builder path(String path)          { this.path = path;           return this; }
        public Builder timestamp(Instant ts)      { this.timestamp = ts;        return this; }
        public ErrorResponse build()              { return new ErrorResponse(this); }
    }
}
