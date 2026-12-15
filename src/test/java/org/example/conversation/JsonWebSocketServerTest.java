package org.example.conversation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;

import java.lang.management.ManagementFactory;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.net.http.WebSocketHandshakeException;
import java.time.Duration;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonWebSocketServerTest {
    private static final Duration DEBUG_TIMEOUT = Duration.ofMinutes(5);
    private static final Duration TIMEOUT = debuggerEnabled() ? DEBUG_TIMEOUT : Duration.ofSeconds(5);
    private static final Duration AUTH_TIMEOUT = debuggerEnabled()
            ? DEBUG_TIMEOUT : JsonWebSocketServer.DEFAULT_AUTH_TIMEOUT;
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String AUTH =
            "{\"AuthenticateRequest\":{\"clientId\":\"test-user\",\"key\":\"test-password\",\"requestId\":10}}";
    private static final String PRIORITY = "{\"PriorityRequest\":{\"requestId\":11,\"siteId\":12}}";
    private static final String UPDATE = "{\"UpdatePriorityRequest\":{\"requestId\":20,\"priorityId\":9}}";
    private static final String END = "{\"EndPriorityRequest\":{\"requestId\":30,\"priorityId\":9}}";
    private static final int SILENT_UPDATE_ID = 21;

    private final BlockingQueue<Session> prioritySessions = new LinkedBlockingQueue<>();
    private final TestHandler handler = new TestHandler();
    private JsonWebSocketServer server;
    private int port;

    @BeforeEach
    void startServer() throws Exception {
        server = new JsonWebSocketServer(
                new InetSocketAddress("127.0.0.1", 0), JsonWebSocketServer.DEFAULT_PATH,
                handler, AUTH_TIMEOUT);
        server.start();
        port = server.awaitListening(TIMEOUT);
    }

    @AfterEach
    void stopServer() throws InterruptedException {
        if (server != null) {
            server.stop(1000);
        }
    }

    @Test
    void connectsAuthenticatesAndDispatchesByAnnotatedRoot() throws Exception {
        try (Client client = new Client(port)) {
            authenticate(client);
            JsonNode acknowledgement = client.exchange(validPriorityRequest(11)).path("PriorityAcknowledgement");
            assertEquals(11, acknowledgement.path("requestId").asInt());
            assertEquals(PriorityAcknowledgementStatusCode.OK.ordinal(), acknowledgement.path("status").asInt(-1));
            assertTrue(acknowledgement.path("priorityId").asLong() > 0);

            JsonNode update = client.exchange(UPDATE).path("UpdatePriorityResponse");
            assertEquals(20, update.path("requestId").asInt());

            JsonNode end = client.exchange(END).path("EndPriorityResponse");
            assertEquals(30, end.path("requestId").asInt());
        }
    }

    @Test
    void sendsOnlyExplicitScheduledResponsesAndAllowsCancellation() throws Exception {
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        try (Client client = new Client(port)) {
            authenticate(client);
            assertEquals(11, client.exchange(validPriorityRequest(11)).at("/PriorityAcknowledgement/requestId").asInt());
            Session session = nextPrioritySession();
            PriorityClientResponder responder = handler.responderFor(session).orElseThrow();

            client.send(UPDATE.replace("\"requestId\":20", "\"requestId\":" + SILENT_UPDATE_ID));
            assertEquals(20, client.exchange(UPDATE).at("/UpdatePriorityResponse/requestId").asInt());

            var cancelled = scheduler.schedule(() -> responder.send(progress(99)), 1, TimeUnit.DAYS);
            assertTrue(cancelled.cancel(false));
            assertTrue(scheduler.schedule(() -> responder.send(progress(1)), 10, TimeUnit.MILLISECONDS)
                    .get(TIMEOUT.toSeconds(), TimeUnit.SECONDS));
            assertEquals(1, client.receive().at("/PriorityResponse/state").asInt());
            EndPriorityResponse end = new EndPriorityResponse();
            end.setRequestId(30);
            assertTrue(scheduler.schedule(() -> responder.send(end), 10, TimeUnit.MILLISECONDS)
                    .get(TIMEOUT.toSeconds(), TimeUnit.SECONDS));
            assertEquals(30, client.receive().at("/EndPriorityResponse/requestId").asInt());

            client.socket.sendClose(WebSocket.NORMAL_CLOSURE, "")
                    .get(TIMEOUT.toSeconds(), TimeUnit.SECONDS);
            client.closed.get(TIMEOUT.toSeconds(), TimeUnit.SECONDS);
            assertFalse(responder.send(progress(3)));
        } finally {
            scheduler.shutdownNow();
        }
    }

    private static PriorityResponse progress(int state) {
        PriorityResponse response = new PriorityResponse();
        response.setState(state);
        return response;
    }

    private static void authenticate(Client client) throws Exception {
        JsonNode authentication = client.exchange(AUTH).path("AuthenticateResponse");
        assertEquals(10, authentication.path("requestId").asInt());
        assertEquals(0, authentication.path("status").asInt(-1));
    }

    private static String validPriorityRequest(int requestId) {
        return "{\"PriorityRequest\":{\"requestId\":" + requestId
                + ",\"siteId\":2002,\"intersectionGeometryRevision\":2"
                + ",\"laneMovements\":[{\"ingressLaneId\":2,\"egressLaneId\":19}],\"arrivalTime\":"
                + (System.currentTimeMillis() + 30_000) + "}}";
    }

    private Session nextPrioritySession() throws InterruptedException {
        Session session = prioritySessions.poll(TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        assertNotNull(session, "Expected a session to handle the priority request");
        return session;
    }

    @Test
    void rejectsApplicationMessageBeforeAuthentication() throws Exception {
        try (Client client = new Client(port)) {
            assertEquals("AUTHENTICATION_REQUIRED", client.exchange(PRIORITY).at("/ErrorResponse/code").asText());
            assertEquals(1008, client.closed.get(TIMEOUT.toSeconds(), TimeUnit.SECONDS));
        }
    }

    @Test
    void rejectsBadCredentialsAndClosesTheConnection() throws Exception {
        try (Client client = new Client(port)) {
            String wrong = "{\"AuthenticateRequest\":{\"clientId\":\"test-user\",\"key\":\"wrong\",\"requestId\":10}}";
            JsonNode authentication = client.exchange(wrong).path("AuthenticateResponse");
            assertEquals(10, authentication.path("requestId").asInt());
            assertEquals(1, authentication.path("status").asInt());
            assertEquals(1008, client.closed.get(TIMEOUT.toSeconds(), TimeUnit.SECONDS));
        }
    }

    @Test
    @DisabledIf("debuggerEnabled")
    void closesAnIdleConnectionAfterTheAuthenticationDeadline() throws Exception {
        long beforeConnecting = System.nanoTime();
        try (Client client = new Client(port)) {
            assertEquals(1008, client.closed.get(TIMEOUT.toSeconds(), TimeUnit.SECONDS));
            long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - beforeConnecting);
            assertTrue(elapsedMillis >= 1800, "The server closed before the authentication deadline");
        }
    }

    @Test
    @DisabledIf("debuggerEnabled")
    void authenticatedConnectionStaysOpenAfterTheDeadline() throws Exception {
        try (Client client = new Client(port)) {
            authenticate(client);
            assertThrows(TimeoutException.class, () -> client.closed.get(2200, TimeUnit.MILLISECONDS));
            assertEquals(20, client.exchange(UPDATE).at("/UpdatePriorityResponse/requestId").asInt());
        }
    }

    @Test
    void acceptsTheConfiguredPathAndRejectsTheDefaultPath() throws Exception {
        JsonWebSocketServer custom = new JsonWebSocketServer(
                new InetSocketAddress("127.0.0.1", 0), "/conversation",
                new PriorityClientMessageHandler(new DemoAuthenticator()), AUTH_TIMEOUT);
        custom.start();
        try {
            int customPort = custom.awaitListening(TIMEOUT);
            ExecutionException refused = assertThrows(ExecutionException.class, () -> new Client(customPort));
            assertInstanceOf(WebSocketHandshakeException.class, refused.getCause());
            try (Client client = new Client(customPort, "/conversation")) {
                authenticate(client);
            }
        } finally {
            custom.stop(1000);
        }
    }

    private static boolean debuggerEnabled() {
        return ManagementFactory.getRuntimeMXBean().getInputArguments().stream()
                .anyMatch(argument -> argument.startsWith("-agentlib:jdwp") || argument.startsWith("-Xrunjdwp"));
    }

    @Test
    void clientsWithTheSameIdUseSeparateRespondersForTheSameSite() throws Exception {
        try (Client first = new Client(port); Client second = new Client(port)) {
            authenticate(first);
            authenticate(second);
            assertEquals(11, first.exchange(validPriorityRequest(11)).at("/PriorityAcknowledgement/requestId").asInt());
            Session firstSession = nextPrioritySession();
            assertEquals(12, second.exchange(validPriorityRequest(12)).at("/PriorityAcknowledgement/requestId").asInt());
            Session secondSession = nextPrioritySession();
            assertEquals("test-user", firstSession.subject());
            assertEquals(firstSession.subject(), secondSession.subject());
            assertNotEquals(firstSession.id(), secondSession.id());

            assertTrue(handler.sendResponse(firstSession, progress(1)));
            assertTrue(handler.sendResponse(secondSession, progress(2)));
            assertEquals(1, first.receive().at("/PriorityResponse/state").asInt());
            assertEquals(2, second.receive().at("/PriorityResponse/state").asInt());
        }
    }

    @Test
    void rejectsInvalidEnvelopesAndKeepsAnAuthenticatedSession() throws Exception {
        try (Client client = new Client(port)) {
            authenticate(client);
            assertEquals("ALREADY_AUTHENTICATED", client.exchange(AUTH).at("/ErrorResponse/code").asText());
            assertEquals("INVALID_MESSAGE", client.exchange(PRIORITY + "{}").at("/ErrorResponse/code").asText());
            String duplicate = "{\"PriorityRequest\":{},\"PriorityRequest\":{}}";
            assertEquals("INVALID_MESSAGE", client.exchange(duplicate).at("/ErrorResponse/code").asText());
            assertEquals("UNKNOWN_MESSAGE_TYPE",
                    client.exchange("{\"PriorityResponse\":{}}").at("/ErrorResponse/code").asText());
            assertEquals(20, client.exchange(UPDATE).at("/UpdatePriorityResponse/requestId").asInt());
        }
    }

    private final class TestHandler extends PriorityClientMessageHandler {
        TestHandler() {
            super(new DemoAuthenticator());
        }

        @Override
        protected void processPriorityRequest(Session session, PriorityRequest request) {
            prioritySessions.add(session);
            super.processPriorityRequest(session, request);
        }

        @Override
        protected void processUpdatePriorityRequest(Session session, UpdatePriorityRequest request) {
            if (request.getRequestId() != SILENT_UPDATE_ID) {
                super.processUpdatePriorityRequest(session, request);
            }
        }
    }

    private static final class Client implements WebSocket.Listener, AutoCloseable {
        private final BlockingQueue<String> received = new LinkedBlockingQueue<>();
        private final CompletableFuture<Integer> closed = new CompletableFuture<>();
        private final StringBuilder fragments = new StringBuilder();
        private final WebSocket socket;

        Client(int port) throws Exception {
            this(port, JsonWebSocketServer.DEFAULT_PATH);
        }

        Client(int port, String path) throws Exception {
            socket = HttpClient.newHttpClient().newWebSocketBuilder()
                    .connectTimeout(TIMEOUT)
                    .buildAsync(URI.create("ws://127.0.0.1:" + port + path), this)
                    .get(TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        }

        JsonNode exchange(String message) throws Exception {
            send(message);
            return receive();
        }

        void send(String message) throws Exception {
            socket.sendText(message, true).get(TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        }

        JsonNode receive() throws Exception {
            String response = received.poll(TIMEOUT.toSeconds(), TimeUnit.SECONDS);
            assertNotNull(response, "Expected a JSON response from the server");
            return JSON.readTree(response);
        }

        @Override
        public void onOpen(WebSocket socket) {
            socket.request(1);
        }

        @Override
        public CompletionStage<?> onText(WebSocket socket, CharSequence data, boolean last) {
            fragments.append(data);
            if (last) {
                received.add(fragments.toString());
                fragments.setLength(0);
            }
            socket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket socket, int statusCode, String reason) {
            closed.complete(statusCode);
            return null;
        }

        @Override
        public void onError(WebSocket socket, Throwable error) {
            closed.completeExceptionally(error);
        }

        @Override
        public void close() {
            socket.abort();
        }
    }
}
