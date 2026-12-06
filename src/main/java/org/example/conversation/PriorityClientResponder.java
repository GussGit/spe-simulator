package org.example.conversation;

@FunctionalInterface
public interface PriorityClientResponder {
    /**
     * Queues a root-wrapped JSON response on one authenticated connection.
     * Safe to call from scheduled tasks. Returns false if the connection has closed.
     */
    boolean send(Object response);
}
