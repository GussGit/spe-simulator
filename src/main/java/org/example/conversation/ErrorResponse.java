package org.example.conversation;

import com.fasterxml.jackson.annotation.JsonRootName;

@JsonRootName("ErrorResponse")
public final class ErrorResponse {
    public final String code;
    public final String message;

    ErrorResponse(String code, String message) {
        this.code = code;
        this.message = message;
    }
}
