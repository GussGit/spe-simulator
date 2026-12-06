# Java WebSocket conversation skeleton

A local WebSocket server that exchanges JSON text messages and authenticates each connection before dispatching application requests. It also exposes a starter HTTP endpoint.

## Run in Eclipse

1. In **File → Import → Maven → Existing Maven Projects**, select the folder containing `pom.xml`. If the project is already open, refresh it, right-click it, and select **Maven → Update Project**.
2. Use a JDK 11 or later. If Eclipse flags **JavaSE-11**, open **Preferences → Java → Installed JREs** and register your JDK, then select it for the **JavaSE-11** execution environment.
3. Open `Main.java` under `src/main/java` in the `org.example.conversation` package. Choose **Run As → Java Application** from that file to launch the updated class.

The Eclipse source roots are `src/main/java` and `src/test/java`. Both use the package `org.example.conversation`. Maven manages the dependency classpath. If dependencies remain unresolved, check **Preferences → Maven → User Settings** and use your working Maven settings, or the included Maven Central settings. [Eclipse Maven integration](https://eclipse.dev/m2e/documentation/m2e-faq.html)

## Run in Terminal

```sh
mvn clean package
java -jar target/websocket-conversation-1.0.0-app.jar
```

If your existing Maven settings point to an unreachable private repository, the project includes a settings file for building with Maven Central:

```sh
mvn -gs maven-central-settings.xml -s maven-central-settings.xml clean package
```

## Endpoints and configuration

Both listeners bind to `127.0.0.1`.

| Setting | Default |
| --- | --- |
| `WS_PORT` | `8081` |
| `WS_PATH` | `/spew` |
| `HTTP_PORT` | `8082` |

Set these as environment variables in your Eclipse run configuration or shell. For example, `WS_PATH=/conversation` changes the WebSocket URL to `ws://127.0.0.1:8081/conversation`.

Open [the example HTTP endpoint](http://127.0.0.1:8082/api/example) while the app is running. A GET request returns `{"message":"Hello from the HTTP endpoint"}`. Adapt the route or response in `ExampleHttpEndpoint.java`.

## Exchange JSON

Send each object as a separate WebSocket text message. The single root key comes from the request class's `@JsonRootName`.

After connecting, send an `AuthenticateRequest` within two seconds:

```json
{"AuthenticateRequest":{"requestId":1,"clientId":"test-user","key":"test-password"}}
```

The demo accepts those credentials and replies with `{"AuthenticateResponse":{"requestId":1,"status":0}}`. An invalid credential pair returns status `1` in an `AuthenticateResponse`, then the server closes the connection with WebSocket code `1008`. The server also closes if the first message is malformed, is a different type, or arrives after the deadline.

Once authenticated, the client can send a priority request on the same connection. Set `arrivalTime` to an upcoming Unix timestamp in milliseconds within the next minute.

```json
{"PriorityRequest":{"requestId":2,"siteId":12,"intersectionGeometryRevision":1,"arrivalTime":1800000000000}}
```

| Request | Response | Method in `PriorityClientMessageHandler` |
| --- | --- | --- |
| `AuthenticateRequest` | `AuthenticateResponse` | `processAuthenticateRequest` |
| `PriorityRequest` | `PriorityAcknowledgement` | `processPriorityRequest` |
| `UpdatePriorityRequest` | `UpdatePriorityResponse` | `processUpdatePriorityRequest` |
| `EndPriorityRequest` | `EndPriorityResponse` | `processEndPriorityRequest` |

The default priority handler sends the acknowledgement produced by the site. Update and end send immediate placeholder responses with the original `requestId`. Unsupported roots, including response roots sent by clients, receive an `ErrorResponse`.

## Add processing logic

The server sends the authentication reply directly. On success it calls `onClientConnected` with the authenticated `Session` and its `PriorityClientResponder`. The handler stores that association until the connection closes. Multiple connections using the same client ID each get their own session and responder.

Edit the corresponding `process…Request` method in `PriorityClientMessageHandler.java`. Each method receives the typed request and session, and calls `sendResponse(session, response)` when the business logic has a reply. It can send several responses or finish without sending one. To add a request type, dispatch its root in `processClientMessage` and use `readRequest` to decode the body.

For delayed responses, call `sendResponse` from a scheduled task or capture the connection's responder from `responderFor(session)`.

```java
ScheduledFuture<?> pending = scheduler.schedule(
        () -> sendResponse(session, progressResponse), 5, TimeUnit.SECONDS);
// If the simulator aborts, cancel any task that has not begun sending.
pending.cancel(false);
```

The sender queues JSON on the original connection and returns `false` after that connection closes. A successful call means the response was queued. Cancelling a task cannot retract a response already queued.

## Test

Run `mvn test`, or right-click the test classes in Eclipse and choose **Run As → JUnit Test**. The tests use local ephemeral ports and cover the configurable path, authentication successes and failures, the idle deadline, typed dispatch, session isolation, and the example HTTP route. The tests supply their own credential.

For breakpoints, use **Debug As → JUnit Test**. A debugger launch gives the test server and client up to five minutes for authentication and I/O. The two deadline-specific tests run during a normal JUnit launch. Running the application itself still enforces the two-second deadline.
