package org.example.conversation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.StreamReadConstraints;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.fasterxml.jackson.databind.SerializationFeature;

import au.gov.nsw.rms.j2735.map.WGS84Coordinate;
import au.gov.nsw.rms.scats.spatial.intgeometryparsing.ITCSGeometryConsumer;
import au.gov.nsw.rms.scats.spatial.intgeometryparsing.ITCSGeometryProvider;
import au.gov.nsw.rms.scats.spatial.intgeometryparsing.RoutePoint;
import au.gov.nsw.rms.scats.spatial.intgeometryparsing.TCSGeometry;
import au.gov.nsw.rms.scats.spatial.intgeometryparsing.TCSSpatialDataAccessor;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import javax.xml.transform.OutputKeys;

/** Processes a client's root-wrapped JSON requests. */
public class PriorityClientMessageHandler implements IResponseScheduler {
    private static final Logger LOGGER = LoggerFactory.getLogger(PriorityClientMessageHandler.class);
    private static final String AUTHENTICATE = rootName(AuthenticateRequest.class);
    private static final String PRIORITY = rootName(PriorityRequest.class);
    private static final String UPDATE_PRIORITY = rootName(UpdatePriorityRequest.class);
    private static final String END_PRIORITY = rootName(EndPriorityRequest.class);
    private static final String ROUTE_REQ = rootName(RouteRequest.class);
    private static final String HEARTBEAT = rootName(HeartbeatRequest.class);

    private final ObjectMapper mapper = new ObjectMapper(JsonFactory.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .streamReadConstraints(StreamReadConstraints.builder().maxNestingDepth(32).build())
            .build())
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(DeserializationFeature.FAIL_ON_NULL_CREATOR_PROPERTIES);
    private final ObjectWriter writer = mapper.writer().with(SerializationFeature.WRAP_ROOT_VALUE);
    private final Map<Session, PriorityClientResponder> responders = new ConcurrentHashMap<>();
    private final Map<Integer, TCSite> prioritySites = new ConcurrentHashMap<>();
    private final Authenticator authenticator;
    
    private TCSSpatialDataAccessor spatialDataAccessor;

    public PriorityClientMessageHandler(Authenticator authenticator) {
        this.authenticator = Objects.requireNonNull(authenticator);
        try {
			spatialDataAccessor = TCSSpatialDataAccessor.getSpatialDataAccessor("XML", 
					new ITCSGeometryProvider() {
						
						@Override
						public boolean isInitialised() {
							// TODO Auto-generated method stub
							return true;
						}
						
						@Override
						public void interrogateAvailableTCSGeometries(ITCSGeometryConsumer tcsGeometryConsumer) {
							// TODO Auto-generated method stub
							
						}
					}, 
					new URI("./intersection-geometries/"), 0.001, 1000, "mapdata");
			List<TCSGeometry> sites = spatialDataAccessor.getAllIntersectionGeometry();
			sites.forEach(site -> {
				TCSite s = new TCSite(site);
				prioritySites.put(s.getSiteNo(), s);
			});
			LOGGER.info("Loaded {} priority sites", sites.size());
		} catch (Exception e) {
			LOGGER.error("Failed to load intersection geometries", e);
		}
    }

    final void onClientConnected(Session session, PriorityClientResponder responder) {
        responders.put(session, responder);
    }

    final void onClientDisconnected(Session session) {
        responders.remove(session);
    }

    /** Finds the responder for this authenticated connection. */
    protected final Optional<PriorityClientResponder> responderFor(Session session) {
        return Optional.ofNullable(responders.get(session));
    }

    protected AuthenticateResponse processAuthenticateRequest(AuthenticateRequest request) {
        return authenticator.authenticate(request);
    }

    protected void processPriorityRequest(Session session, PriorityRequest request) {
        TCSite site = prioritySites.get(request.getSiteId());
        if (site == null)
        {
        	PriorityAcknowledgement ack = new PriorityAcknowledgement(request.getRequestId(), PriorityAcknowledgementStatusCode.INVALID_SITEID.ordinal(), -1l);
        	sendResponse(session, ack);
        }
        else
        {
        	sendResponse(session, site.processPriorityRequest(session, request, this));
        }
    }

    protected void processUpdatePriorityRequest(Session session, UpdatePriorityRequest request) {
    	
    	TCSite reqSite = TCSite.getSiteByPriorityId(request.getPriorityId());
    	if (reqSite != null)
    	{
    		UpdatePriorityResponse resp = reqSite.processUpdatePriorityRequest(session, request, this);
            sendResponse(session, resp);
    	}
    	else
    	{
			LOGGER.debug("Rejecting update for unknown priority ID {}", request.getPriorityId());
            UpdatePriorityResponse resp = new UpdatePriorityResponse();
            resp.setRequestId(request.getRequestId());
            resp.setStatus(UpdatePriorityResponseStatusCode.INVALID_PRIORITYID.ordinal());
            sendResponse(session, resp);
    	}

    }

    protected void processEndPriorityRequest(Session session, EndPriorityRequest request) {
        EndPriorityResponse response = new EndPriorityResponse();
        response.setRequestId(request.getRequestId());
        PriorityResponse cancelResp = null;
    	TCSite site = TCSite.getSiteByPriorityId(request.getPriorityId());
    	if (site != null)
    	{
    		cancelResp = site.processEndPriorityRequest(session, request, this);
    		response.setStatus(EndPriorityResponseStatusCode.OK.ordinal());
    	}
    	else
    	{
			LOGGER.debug("Rejecting end request for unknown priority ID {}", request.getPriorityId());
    		response.setStatus(EndPriorityResponseStatusCode.INVALID_PRIORITYID.ordinal());
    	}
        response.setRequestId(request.getRequestId());
        sendResponse(session, response);
        if (cancelResp != null)
        {
        	sendResponse(session, cancelResp);
        }
    }
    
    protected void processRouteRequest(Session session, RouteRequest request)
    {
    	List<RoutePoint> routePoints = new ArrayList<>();
    	request.getRoute().getPathPoint().forEach(pp -> {
    		RoutePoint rp = new RoutePoint();
    		rp.setCoordinates(new WGS84Coordinate(pp.getCoordinate().getLat(), pp.getCoordinate().getLon(), 0));
    		rp.setPassengerStopId(pp.getPassengerStopId());
    		routePoints.add(rp);
    	});
    	List<RoutePoint> withSites = spatialDataAccessor.getRouteSites(routePoints, 0);
    	Route rte = new Route();
    	List<PathPoint> withSitesPath = new ArrayList<>();
    	withSites.forEach(wsp -> {
    		withSitesPath.add(PathPoint.fromRoutePoint(wsp));
    	});
    	RouteResponse response = new RouteResponse();
    	response.setRequestId(request.getRequestId());
    	response.setRoute(new Route());
    	response.getRoute().setPathPoint(withSitesPath);
    	response.setStatus(0);
    	sendResponse(session, response);
    }
    
    protected void processHearbeatRequest(Session session, HeartbeatRequest hbReq)
    {
    	HeartbeatResponse hbResp = new HeartbeatResponse();
    	hbResp.setRequestId(hbReq.getRequestId());
    	sendResponse(session, hbResp);
    }

    /** Queues a response for this session and returns false if its connection has closed. */
    protected final boolean sendResponse(Session session, Object response) {
        PriorityClientResponder responder = responders.get(session);
        return responder != null && responder.send(response);
    }

    AuthenticationReply authenticate(String text) {
        try {
            Map.Entry<String, JsonNode> message = readMessage(text);
            if (message == null) {
                return new AuthenticationReply(invalidMessage(), null);
            }
            if (!AUTHENTICATE.equals(message.getKey())) {
                return new AuthenticationReply(
                        new ErrorResponse("AUTHENTICATION_REQUIRED", "Send AuthenticateRequest first"), null);
            }
            if (!message.getValue().isObject()) {
                return new AuthenticationReply(invalidMessage(), null);
            }

            AuthenticateRequest request = readRequest(message.getValue(), AuthenticateRequest.class);
            AuthenticateResponse response = processAuthenticateRequest(request);
            Session session = Objects.equals(response.getStatus(), AuthenticationResponseStatusCode.OK.ordinal())
                    ? new Session(request.clientId()) : null;
            return new AuthenticationReply(response, session);
        } catch (JsonProcessingException malformed) {
            return new AuthenticationReply(invalidMessage(), null);
        }
    }

    void receive(Session session, String text) {
        try {
            Map.Entry<String, JsonNode> message = readMessage(text);
            if (message == null || !message.getValue().isObject()) {
                sendResponse(session, invalidMessage());
                return;
            }
            if (AUTHENTICATE.equals(message.getKey())) {
                sendResponse(session,
                        new ErrorResponse("ALREADY_AUTHENTICATED", "This connection is already authenticated"));
                return;
            }
            processClientMessage(session, message.getKey(), message.getValue());
        } catch (JsonProcessingException malformed) {
            sendResponse(session, invalidMessage());
        }
    }

    /** Dispatches authenticated requests by their JSON root. */
    protected void processClientMessage(Session session, String type, JsonNode body) throws JsonProcessingException {
        if (PRIORITY.equals(type)) {
            processPriorityRequest(session, readRequest(body, PriorityRequest.class));
        } else if (UPDATE_PRIORITY.equals(type)) {
            processUpdatePriorityRequest(session, readRequest(body, UpdatePriorityRequest.class));
        } else if (END_PRIORITY.equals(type)) {
            processEndPriorityRequest(session, readRequest(body, EndPriorityRequest.class));
        } else if (ROUTE_REQ.equals(type)) {
        	processRouteRequest(session, readRequest(body, RouteRequest.class));
        }
        else if (HEARTBEAT.equals(type))
        {
        	processHearbeatRequest(session, readRequest(body, HeartbeatRequest.class));
        }
        else {
            sendResponse(session, new ErrorResponse("UNKNOWN_MESSAGE_TYPE", "No handler is registered for this request"));
        }
    }

    protected final <T> T readRequest(JsonNode body, Class<T> type) throws JsonProcessingException {
        return mapper.treeToValue(body, type);
    }

    String serialize(Object body) {
        try {
            return writer.writeValueAsString(Objects.requireNonNull(body));
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("Could not serialize a response", failure);
        }
    }

    private Map.Entry<String, JsonNode> readMessage(String text) throws JsonProcessingException {
        JsonNode envelope = mapper.readTree(text);
        if (envelope == null || !envelope.isObject() || envelope.size() != 1) {
            return null;
        }
        return envelope.properties().iterator().next();
    }

    private static ErrorResponse invalidMessage() {
        return new ErrorResponse("INVALID_MESSAGE", "Expected one JSON request root with a valid object body");
    }

    private static String rootName(Class<?> type) {
        JsonRootName annotation = type.getAnnotation(JsonRootName.class);
        if (annotation == null || annotation.value().isBlank()) {
            throw new IllegalArgumentException(type.getName() + " needs a @JsonRootName");
        }
        return annotation.value();
    }

    static final class AuthenticationReply {
        final Object body;
        final Session session;

        AuthenticationReply(Object body, Session session) {
            this.body = body;
            this.session = session;
        }
    }

	@Override
	public ScheduledFuture<?> schedulePriorityResponse(Session session, PriorityResponse priorityResponse, int delay) {
		return Executors.newSingleThreadScheduledExecutor().schedule(new Runnable() {
			
			@Override
			public void run() {
				LOGGER.debug("Sending priority response for priority ID {} with state {}",
				        priorityResponse.getPriorityId(), priorityResponse.getState());
				responders.get(session).send(priorityResponse);
			}
		}, delay, TimeUnit.MILLISECONDS);		
	}
}
