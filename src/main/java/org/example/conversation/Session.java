package org.example.conversation;

import java.time.Instant;
import java.util.UUID;

/** The authenticated identity for the lifetime of a single WebSocket connection. */
public final class Session {
    private final UUID id = UUID.randomUUID();
    private final Instant establishedAt = Instant.now();
    private final String subject;

    Session(String subject) {
        this.subject = subject;
    }

    public UUID id() {
        return id;
    }

    public String subject() {
        return subject;
    }

    public Instant establishedAt() {
        return establishedAt;
    }
}
