package org.example.conversation;

import java.net.URISyntaxException;
import java.util.List;


import com.fasterxml.jackson.core.JsonProcessingException;


public interface ISPEAccessor {
	public void init(String uri, IPriorityTracker pTracker/*, IProgressReporter reporter*/) throws URISyntaxException;
	public void requestPriority(int requestId, int tcsNo, int ingressLane, int egressLane, int score, Long arrivalTime, int vehicleId, int veicleType, long tripId, int geometryRevision, Double lat, Double lng, Long parentId, Integer offset) throws JsonProcessingException;
	public void requestPriority(int requestId, int tcsNo, int ingressLane, int egressLane, int score, long arrivalTime, long tripId) throws JsonProcessingException;
	public void cancelPriority(int requestId, long priorityId, int reason, Double lat, Double lng);
	public void updatePriority(int requestId, long priorityId, int score, long arrivalTime, Double lat, Double lng);
	public void registerForIntersectionGeometryVersionChange();
	public void issueIntGeometryRequest(int requestId, int siteId, int standard) throws JsonProcessingException;
	public void registerTrip(int requestId, String tripName, int vehicleId, int vehicleType);
	public void issueHeartbeatRequest() throws JsonProcessingException;
	//public void issueRouteRequest(int requestId, String routeId, int routeUsage, List<RoutePoint> route) throws JsonProcessingException;
	public void issueRouteRequest(int requestId, String routeId, int routeUsage, List<PathPoint> route) throws JsonProcessingException;
	public void registerForConfigurationChange();
}
