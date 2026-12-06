package org.example.conversation;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Optional;

/** Local example. Replace this validator when the real credential store is available. */
final class DemoAuthenticator implements Authenticator {
    private static final String USERNAME = "test-user";
    private static final byte[] PASSWORD = "test-password".getBytes(StandardCharsets.UTF_8);

    @Override
    public AuthenticateResponse authenticate(AuthenticateRequest request) {
        if (USERNAME.equals(request.clientId()) && MessageDigest.isEqual(
                PASSWORD, request.key().getBytes(StandardCharsets.UTF_8))) {
        	return new AuthenticateResponse(request.requestId(), AuthenticationResponseStatusCode.OK.ordinal());
        }
        else
        {
        	return new AuthenticateResponse(request.requestId(), AuthenticationResponseStatusCode.BAD_ID_OR_KEY.ordinal());
        }
    }
}
