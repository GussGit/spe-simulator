package org.example.conversation;

import org.java_websocket.WebSocket;
import org.java_websocket.drafts.Draft;
import org.java_websocket.drafts.Draft_6455;
import org.java_websocket.exceptions.InvalidDataException;
import org.java_websocket.exceptions.WebsocketNotConnectedException;
import org.java_websocket.framing.CloseFrame;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.handshake.ServerHandshakeBuilder;
import org.java_websocket.protocols.Protocol;
import org.java_websocket.server.WebSocketServer;

import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;

public final class JsonWebSocketServer extends WebSocketServer {
    public static final String DEFAULT_PATH = "/spew";
    static final Duration DEFAULT_AUTH_TIMEOUT = Duration.ofSeconds(2);
    private static final int MAX_MESSAGE_BYTES = 64 * 1024;
    private static final System.Logger LOG = System.getLogger(JsonWebSocketServer.class.getName());

    private final String path;
    private long authTimeoutNanos = 30000000000l;
    private final PriorityClientMessageHandler handler;
    private final ConcurrentMap<WebSocket, Connection> connections = new ConcurrentHashMap<>();
    private final CompletableFuture<Integer> listening = new CompletableFuture<>();
    private final ScheduledThreadPoolExecutor deadlines = new ScheduledThreadPoolExecutor(1, task -> {
        Thread thread = new Thread(task, "websocket-auth-deadline");
        thread.setDaemon(true);
        return thread;
    });

    public JsonWebSocketServer(InetSocketAddress address, PriorityClientMessageHandler handler) {
        this(address, DEFAULT_PATH, handler);
    }

    public JsonWebSocketServer(InetSocketAddress address, String path, PriorityClientMessageHandler handler) {
        this(address, path, handler, DEFAULT_AUTH_TIMEOUT);
    }

    JsonWebSocketServer(InetSocketAddress address, String path, PriorityClientMessageHandler handler,
                        Duration authTimeout) {
        super(address, 2, List.of(new Draft_6455(
                List.of(), List.of(new Protocol("")), MAX_MESSAGE_BYTES)));
        if (path == null || !path.matches("/[A-Za-z0-9._~/-]*")) {
            throw new IllegalArgumentException("WS_PATH must be a URL path such as /ws");
        }
        this.path = path;
        authTimeoutNanos = authTimeout.toNanos();
        if (authTimeoutNanos <= 0) {
            throw new IllegalArgumentException("Authentication timeout must be positive");
        }
        this.handler = Objects.requireNonNull(handler);
        deadlines.setRemoveOnCancelPolicy(true);
    }

    public int awaitListening(Duration timeout)
            throws InterruptedException, ExecutionException, TimeoutException {
        return listening.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
    }

    @Override
    public ServerHandshakeBuilder onWebsocketHandshakeReceivedAsServer(
            WebSocket connection, Draft draft, ClientHandshake request) throws InvalidDataException {
        if (!path.equals(request.getResourceDescriptor())) {
            throw new InvalidDataException(CloseFrame.REFUSE, "WebSocket endpoint not found");
        }
        return super.onWebsocketHandshakeReceivedAsServer(connection, draft, request);
    }

    @Override
    public void onOpen(WebSocket connection, ClientHandshake handshake) {
        Connection state = new Connection(connection);
        connections.put(connection, state);
        try {
            state.armDeadline();
        } catch (RejectedExecutionException stopped) {
            connections.remove(connection, state);
            connection.close(CloseFrame.GOING_AWAY, "Server stopping");
        }
    }

    @Override
    public void onMessage(WebSocket connection, String message) {
        long receivedAt = System.nanoTime();
        Connection state = connections.get(connection);
        if (state == null || !connection.isOpen() || !state.acceptMessage(receivedAt)) {
            return;
        }
        try {
            state.receive(message);
        } catch (RuntimeException failure) {
            LOG.log(System.Logger.Level.ERROR, "Message processing failed: {0}", failure.getClass().getName());
            connection.close(CloseFrame.UNEXPECTED_CONDITION, "Message processing failed");
        }
    }

    @Override
    public void onMessage(WebSocket connection, ByteBuffer message) {
        Connection state = connections.get(connection);
        int code = state != null && state.phase.get() == Phase.WAITING
                ? CloseFrame.POLICY_VALIDATION : CloseFrame.REFUSE;
        connection.close(code, "Use JSON text messages");
    }

    @Override
    public void onClose(WebSocket connection, int code, String reason, boolean remote) {
        Connection state = connections.remove(connection);
        if (state != null) {
            state.phase.set(Phase.CLOSED);
            state.cancelDeadline();
            state.detachSession();
        }
    }

    @Override
    public void onError(WebSocket connection, Exception error) {
        if (!listening.completeExceptionally(error)) {
            LOG.log(System.Logger.Level.WARNING, "WebSocket error: {0}", error.getClass().getName());
        }
    }

    @Override
    public void onStart() {
        listening.complete(getPort());
    }

    @Override
    public void stop(int timeout, String closeMessage) throws InterruptedException {
        try {
            super.stop(timeout, closeMessage);
        } finally {
            deadlines.shutdownNow();
        }
    }

    // Only the first message and the timer compete for the connection state.
    private enum Phase {
        WAITING, FIRST_MESSAGE_RECEIVED, CLOSED
    }

    private final class Connection {
        private final WebSocket socket;
        private final long openedAt = System.nanoTime();
        private final AtomicReference<Phase> phase = new AtomicReference<>(Phase.WAITING);
        private volatile ScheduledFuture<?> deadline;
        private volatile Session session;

        private Connection(WebSocket socket) {
            this.socket = socket;
        }

        private void receive(String message) {
            Session authenticated = session;
            if (authenticated != null) {
                handler.receive(authenticated, message);
                return;
            }

            PriorityClientMessageHandler.AuthenticationReply reply = handler.authenticate(message);
            if (send(handler.serialize(reply.body))) {
                if (reply.session == null) {
                    socket.close(CloseFrame.POLICY_VALIDATION, "Authentication required");
                } else {
                    attachSession(reply.session);
                }
            }
        }

        private synchronized void attachSession(Session authenticated) {
            if (phase.get() != Phase.CLOSED && socket.isOpen()) {
                handler.onClientConnected(authenticated, this::sendResponse);
                session = authenticated;
            }
        }

        private synchronized void detachSession() {
            if (session != null) {
                handler.onClientDisconnected(session);
                session = null;
            }
        }

        private boolean sendResponse(Object body) {
            return socket.isOpen() && send(handler.serialize(body));
        }

        private boolean send(String text) {
            if (!socket.isOpen()) {
                return false;
            }
            try {
                socket.send(text);
                return true;
            } catch (WebsocketNotConnectedException disconnected) {
                return false;
            }
        }

        private void armDeadline() {
            long remaining = authTimeoutNanos - (System.nanoTime() - openedAt);
            deadline = deadlines.schedule(this::expire, remaining, TimeUnit.NANOSECONDS);
            if (phase.get() != Phase.WAITING) {
                cancelDeadline();
            }
        }

        private boolean acceptMessage(long receivedAt) {
            Phase current = phase.get();
            if (current != Phase.WAITING) {
                return current == Phase.FIRST_MESSAGE_RECEIVED;
            }
            if (receivedAt - openedAt >= authTimeoutNanos) {
                expire();
                return false;
            }
            if (phase.compareAndSet(Phase.WAITING, Phase.FIRST_MESSAGE_RECEIVED)) {
                cancelDeadline();
                return true;
            }
            return false;
        }

        private void expire() {
            if (phase.compareAndSet(Phase.WAITING, Phase.CLOSED)) {
                socket.close(CloseFrame.POLICY_VALIDATION, "Authentication timed out");
            }
        }

        private void cancelDeadline() {
            ScheduledFuture<?> pending = deadline;
            if (pending != null) {
                pending.cancel(false);
            }
        }
    }
}
