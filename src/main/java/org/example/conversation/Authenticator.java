package org.example.conversation;

@FunctionalInterface
public interface Authenticator {
    /** Returns the authentication response with status {@link AuthenticationResponseStatusCode#OK} (0) on success. */
    AuthenticateResponse authenticate(AuthenticateRequest request);
}
