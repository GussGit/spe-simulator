package org.example.conversation;

/*
package au.net.prioritize.access;

import au.gov.nsw.rms.its.scats.spe..clientmessages.AuthenticateRequest;
import au.gov.nsw.rms.its.scats.spe..clientmessages.AuthenticateResponse;
import au.gov.nsw.rms.its.scats.spe..clientmessages.ClientMessage;
import au.gov.nsw.rms.its.scats.spe..clientmessages.EndPriorityRequest;
import au.gov.nsw.rms.its.scats.spe..clientmessages.EndPriorityResponse;
import au.gov.nsw.rms.its.scats.spe..clientmessages.IntersectionGeometryChangeMonitorAcknowledgement;
import au.gov.nsw.rms.its.scats.spe..clientmessages.IntersectionGeometryChangeMonitorRequest;
import au.gov.nsw.rms.its.scats.spe..clientmessages.IntersectionGeometryChangeMonitorResponse;
import au.gov.nsw.rms.its.scats.spe..clientmessages.IntersectionGeometryRequest;
import au.gov.nsw.rms.its.scats.spe..clientmessages.IntersectionGeometryResponse;
import au.gov.nsw.rms.its.scats.spe..clientmessages.IntersectionGeometryRevision;
import au.gov.nsw.rms.its.scats.spe..clientmessages.LaneMovement;
import au.gov.nsw.rms.its.scats.spe..clientmessages.Location;
import au.gov.nsw.rms.its.scats.spe..clientmessages.PathPoint;
import au.gov.nsw.rms.its.scats.spe..clientmessages.PriorityAcknowledgement;
import au.gov.nsw.rms.its.scats.spe..clientmessages.PriorityConfigurationChangeMonitorRequest;
import au.gov.nsw.rms.its.scats.spe..clientmessages.PriorityRequest;
import au.gov.nsw.rms.its.scats.spe..clientmessages.PriorityResponse;
import au.gov.nsw.rms.its.scats.spe..clientmessages.Route;
import au.gov.nsw.rms.its.scats.spe..clientmessages.RouteRequest;
import au.gov.nsw.rms.its.scats.spe..clientmessages.RouteResponse;
import au.gov.nsw.rms.its.scats.spe..clientmessages.TripRegistrationRequest;
import au.gov.nsw.rms.its.scats.spe..clientmessages.TripRegistrationResponse;
import au.gov.nsw.rms.its.scats.spe..clientmessages.UpdatePriorityRequest;
import au.gov.nsw.rms.its.scats.spe..clientmessages.UpdatePriorityResponse;
import au.gov.nsw.rms.its.scats.spe..clientmessages.Vehicle;
import au.gov.nsw.rms.its.scats.spe..clientmessages.VehicleDynamics;
import au.net.prioritize.accessapp.IProgressReporter;
import au.net.prioritize.accessapp.TimeTracker;
*/
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

/**
 * Provides access to SPE through the web (the )
 * @author ghassanjarjees
 *
 */

public class SPEAccessorWeb implements ISPEAccessor, SPEWIntegrationHelper.MessageHandler {
	
	private SPEWIntegrationHelper Accessor;
	//private IProgressReporter reporter;
	
	private boolean isAuthenticated = false;
	
	private IPriorityTracker priorityTracker;
	
	private String clientId;
	private String password;

	private boolean intGeometryChangeResponseReceived = false;
	
	private ObjectMapper mapper = new ObjectMapper();

	
	public boolean isIntGeometryChangeResponseReceived() {
		return intGeometryChangeResponseReceived;
	}



	public void setIntGeometryChangeResponseReceived(boolean intGeometryChangeResponseReceived) {
		this.intGeometryChangeResponseReceived = intGeometryChangeResponseReceived;
	}



	public SPEAccessorWeb(String URI/*, IProgressReporter rep*/, String cId, String pwd) throws URISyntaxException {
		super();
		mapper.enable(SerializationFeature.WRAP_ROOT_VALUE);		
//		reporter = rep;
		Accessor = new SPEWIntegrationHelper(new URI(URI));
		Accessor.setMessageHandler(this);
		this.clientId = cId;
		this.password = pwd;
		requestAuthentication();
	}
	
	
	
	public void setPriorityTracker(IPriorityTracker priorityTracker) {
		this.priorityTracker = priorityTracker;
	}



	public SPEAccessorWeb() {
		super();
	}

	private void requestAuthentication()
	{
		AuthenticateRequest req = new AuthenticateRequest(10, clientId, password);
		//req.setClientId(clientId);
		//req.setRequestId(10);
		//req.setKey(password);
		try 
		{
			String jSON = mapper.writeValueAsString(req);
			///reporter.reportProgress("Sending authentication request: " + jSON);
			Accessor.sendMessage(jSON);
		} catch (JsonProcessingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
	

	@Override
	public void handleMessage(String message) {
//		reporter.reportProgress("Received  message: " + message);
		ObjectMapper mapper = new ObjectMapper();
		mapper.enable(DeserializationFeature.UNWRAP_ROOT_VALUE);

		int firstQuotePos = message.indexOf('\"');
		if(firstQuotePos == -1)
		{
//			throw new InvalidClientMessageException("No valid message type found");
			return;
		}
		int secondQuotePos = message.indexOf('\"', firstQuotePos + 1);
		if(secondQuotePos == -1)
		{
//			throw new InvalidClientMessageException("No valid message type found");
			return;
		}
		String messageType = message.substring(firstQuotePos + 1, secondQuotePos);
		
		try
		{

			if (messageType.equals("AuthenticateResponse"))
			{
				System.out.println("Received AuthenticateResponse: " + message);
					AuthenticateResponse authResp = mapper.readValue(message, AuthenticateResponse.class);
					if (authResp.getStatus() == 0)
						isAuthenticated = true;
					return;
			}
			else if (messageType.equals("PriorityResponse"))
			{
				System.out.println("Received PriorityResponse: " + message);
				PriorityResponse resp = mapper.readValue(message, PriorityResponse.class);
				//priorityTracker.respReceived(resp.getState(), resp.getPriorityId());
			}
			else if (messageType.equals("PriorityAcknowledgement"))
			{
				System.out.println("Received PriorityAcknowledgement: " + message);
				PriorityAcknowledgement ack = mapper.readValue(message, PriorityAcknowledgement.class);
				long priorityId = -1;
				if (ack.getStatus() == 0)
				{
//					priorityTracker.setPriorityId(ack.getRequestId(), ack.getPriorityId(), ack.getStatus());
					priorityId = ack.getPriorityId();
				}
				else
					priorityId = -1;
//				priorityTracker.ackReceived(ack.getStatus(), ack.getRequestId(), priorityId);
//				reporter.reportProgress(TimeTracker.getLocalTime() + ", Priority acknowledgement: " + priorityId + ", " + ack.getRequestId() + ", " + ack.getStatus());
			}
			else if (messageType.equals("UpdatePriorityResponse"))
			{
				UpdatePriorityResponse resp = mapper.readValue(message,  UpdatePriorityResponse.class);
//				reporter.reportProgress(TimeTracker.getLocalTime() + ", Update priority response: " + resp.getRequestId() + ", " + resp.getStatus());
				priorityTracker.updateRespReceived(resp.getStatus(), 0);
			}
			/*
			else if (messageType.equals(ClientMessage.CLIENTMSGTYPE_INTERSECTIONGEOMETRYCHANGEMONITORACKNOWLEDGEMENT))
			{
				IntersectionGeometryChangeMonitorAcknowledgement ack = mapper.readValue(message,  IntersectionGeometryChangeMonitorAcknowledgement.class);
				reporter.reportProgress("Received IntersectionGeometryChangeMonitorAcknowledgement, request id: " + ack.getRequestId());
			}
			else if (messageType.equals(ClientMessage.CLIENTMSGTYPE_INTERSECTIONGEOMETRYCHANGEMONITORRESPONSE))
			{
				IntersectionGeometryChangeMonitorResponse resp = mapper.readValue(message, IntersectionGeometryChangeMonitorResponse.class);
				ArrayList<IntersectionGeometryRevision> changed = resp.getIntersectionGeometryRevisions();
				reporter.reportProgress("Received IntersectionGeometryChangeMonitorResponse with: " + changed.size() + " entries");
				if (changed.size() > 0)
					reporter.reportProgress("First entriy: " + changed.get(0).getSiteId());
//				issueIntGeometryRequest(500, changed.get(0).getSiteId(), 2016);
				priorityTracker.intersectionGeometryRevisionChanged(changed);
				intGeometryChangeResponseReceived = true;
//				for (IntersectionGeometryRevision IntersectionGeometryRevision : changed) {
//					reporter.reportProgress(IntersectionGeometryRevision.getSiteId() + ", " + IntersectionGeometryRevision.getRevision());
//				}
			}
			else if (messageType.equals(ClientMessage.CLIENTMSGTYPE_TRIPREGISTRATIONRESPONSE))
			{
				TripRegistrationResponse resp = mapper.readValue(message, TripRegistrationResponse.class);
				if (resp.getStatus() == 0)
				{
					priorityTracker.setTripId(resp.getRequestId(), resp.getTripId());
				}
				else
				{
					reporter.reportProgress("Client trip: " + resp.getRequestId() + " not registered because: " + resp.getStatus());
				}
			}
			*/
			else if (messageType.equals("EndPriorityResponse"))
			{
				EndPriorityResponse resp = mapper.readValue(message,  EndPriorityResponse.class);
//				reporter.reportProgress(TimeTracker.getLocalTime() + ", End priority response: " + resp.getRequestId() + ", " + resp.getStatus());
				priorityTracker.endRespReceived(resp.getStatus(), resp.getRequestId());
			}
			/*
			else if (messageType.equals(ClientMessage.CLIENTMSGTYPE_ROUTERESPONSE))
			{
				reporter.reportProgress(message);
				RouteResponse rresp = mapper.readValue(message, RouteResponse.class);
//				logRouteResponse(rresp);
				reporter.reportProgress(TimeTracker.getLocalTime() + ", Route Response: " + rresp.getRequestId() + ", " + rresp.getStatus());
				List<RoutePoint> points = rresp.getRoute() != null ? new ArrayList<RoutePoint>() : null;
				if (rresp.getRoute() != null)
				{
					for (int i = 0; i < rresp.getRoute().getPathPoint().size(); i++)
					{
						PathPoint pp = rresp.getRoute().getPathPoint().get(i);
						RoutePoint rp = null;
						if (pp.getPrioritySite() != null)
						{
							rp = new RoutePoint(pp.getCoordinate().getLat().floatValue(), pp.getCoordinate().getLon().floatValue(), pp.getPassengerStopId(), pp.getPrioritySite().getSiteId(), pp.getPrioritySite().getIntersectionGeometryRevision(), pp.getPrioritySite().getLaneMovements().get(0).getIngressLaneId(), pp.getPrioritySite().getLaneMovements().get(0).getEgressLaneId());
							if (pp.getPrioritySite().getLaneMovements().size() > 1)
							{
								for (int j = 1; j < pp.getPrioritySite().getLaneMovements().size(); j++)
								{
									rp.addSecondarySiteMovement(pp.getPrioritySite().getLaneMovements().get(j).getIngressLaneId(), pp.getPrioritySite().getLaneMovements().get(j).getEgressLaneId());
								}
							}
						}
						else
							rp = new RoutePoint(pp.getCoordinate().getLat().floatValue(), pp.getCoordinate().getLon().floatValue(), pp.getPassengerStopId());
						points.add(rp);
					}
				}
				priorityTracker.routeResponseReceived(rresp.getStatus(), rresp.getRoute().getRouteId(), rresp.getRoute().getUsage(), points);
			}
			else if (messageType.equals(ClientMessage.CLIENTMSGTYPE_INTERSECTIONGEOMETRYRESPONSE))
			{
				reporter.reportProgress(message);
				IntersectionGeometryResponse resp = mapper.readValue(message, IntersectionGeometryResponse.class);
				priorityTracker.intersectionGeometryReceived(resp);
				
			}
			else if (messageType.equals(ClientMessage.CLIENTMSGTYPE_SPECONFIGURATIONCHANGEMONITORACKNOWLEDGEMENT))
			{
				reporter.reportProgress(message);
			}
			else if (messageType.equals(ClientMessage.CLIENTMSGTYPE_SPECONFIGURATIONCHANGEMONITORRESPONSE))
			{
				reporter.reportProgress(message);
			}
			*/

		}  catch (JsonParseException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (JsonMappingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
	/*
	private void logRouteResponse(RouteResponse r)
	{
		try {
			PrintStream ps = new PrintStream(new File(r.getRoute().getRouteId() + ".csv"));
			List<PathPoint> points = r.getRoute().getPathPoint();
			for (PathPoint p : points) {
				String pt = p.getCoordinate().getLat() + "," + p.getCoordinate().getLon();
				String site = "";
				if (p.getPrioritySite() != null)
				{
					site = "," + p.getPrioritySite().getSiteId();
					for (LaneMovement m : p.getPrioritySite().getLaneMovements())
					{
						site += ("," + m.getIngressLaneId().intValue() + "," + m.getEgressLaneId().intValue());
					}
					site += ("," + p.getPrioritySite().getIntersectionGeometryRevision());
				}
				String pStop = "";
				if (p.getPassengerStopId() != null)
				{
					pStop = ("," + p.getPassengerStopId());
				}
				ps.println(pt + site + pStop);
			}
			ps.close();
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
	*/

	@Override
	public void requestPriority(int requestId, int tcsNo, int ingressLane,
								int egressLane, int score, Long arrivalTime,
								int vehicleId, int vehicleType, long tripId, int revision,
								Double lat, Double lng, Long parent, Integer offset) throws JsonProcessingException 
	{
//		reporter.reportProgress("requestPriority called");
		PriorityRequest pRequest = new PriorityRequest();
		pRequest.setOffset(offset);
		pRequest.setOffsetFrom(parent);
		if (tripId < 0)
		{
			Vehicle vehicle = new Vehicle();
			vehicle.setVehicleId(vehicleId);
			vehicle.setVehicleType(vehicleType);
			pRequest.setVehicle(vehicle);
		}
		else
		{
			pRequest.setTripId(tripId);
		}		
		pRequest.setArrivalTime(arrivalTime);
		ArrayList<LaneMovement> laneMovements = new ArrayList<>();
		LaneMovement laneMovement = new LaneMovement();
		laneMovement.setIngressLaneId(ingressLane);
		laneMovement.setEgressLaneId(egressLane);
		laneMovements.add(laneMovement);
		pRequest.setLaneMovements(laneMovements);
		pRequest.setRequestId(requestId);
		pRequest.setScore(score);
		pRequest.setSiteId(tcsNo);
		pRequest.setIntersectionGeometryRevision(revision);
		if (lat != null && lng != null)
		{
			VehicleDynamics vDynamics = new VehicleDynamics();
			Location location = new Location();
			location.setLat(lat);
			location.setLon(lng);
			location.setZ(0);
			vDynamics.setVehicleLocation(location);
			vDynamics.setNoOfOccupants(10);
			vDynamics.setSampleTime(Calendar.getInstance().getTimeInMillis());
			vDynamics.setVehicleSpeed(12);
			pRequest.setVehicleDynamics(vDynamics);
			
		}
		String jSON = mapper.writeValueAsString(pRequest);
//		String arrival = arrivalTime != null ? (arrivalTime - TimeTracker.getLocalTime()) + " millis" : offset + " seconds from parent";
//		reporter.reportProgress(TimeTracker.getLocalTime() + " - Sending priority request, time till arrival: " + arrival + " -  "  + jSON);
		Accessor.sendMessage(jSON);
	}

	@Override
	public void cancelPriority(int requestId, long priorityId, int reason, Double lat, Double lng) 
	{
//		reporter.reportProgress("cancelPriority called");
		EndPriorityRequest endPriority = new EndPriorityRequest();
		endPriority.setPriorityId(priorityId);
		endPriority.setRequestId(requestId);
		endPriority.setReason(reason);
		if (lat != null && lng != null)
		{
			VehicleDynamics vDynamics = new VehicleDynamics();
			Location location = new Location();
			location.setLat(lat);
			location.setLon(lng);
			location.setZ(0);
			vDynamics.setVehicleLocation(location);
			vDynamics.setNoOfOccupants(10);
			vDynamics.setSampleTime(Calendar.getInstance().getTimeInMillis());
			vDynamics.setVehicleSpeed(12);
			endPriority.setVehicleDynamics(vDynamics);
		}
		try {
			String jSON = mapper.writeValueAsString(endPriority);
//			reporter.reportProgress(TimeTracker.getLocalTime() +  " - Sending cancel priority request: " + jSON);
			Accessor.sendMessage(jSON);
		} catch (JsonProcessingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	@Override
	public void updatePriority(int requestId, long priorityId, int score,
							   long arrivalTime, Double lat, Double lng)
	{
//		reporter.reportProgress(TimeTracker.getLocalTime() + " updatePriority called");
		UpdatePriorityRequest updateReq = new UpdatePriorityRequest();
		updateReq.setArrivalTime(arrivalTime);
		updateReq.setPriorityId(priorityId);
		updateReq.setScore(score);
		updateReq.setRequestId(requestId);
		if (lat != null && lng != null)
		{
			if (lat != null && lng != null)
			{
				VehicleDynamics vDynamics = new VehicleDynamics();
				Location location = new Location();
				location.setLat(lat);
				location.setLon(lng);
				location.setZ(0);
				vDynamics.setVehicleLocation(location);
				vDynamics.setNoOfOccupants(10);
				vDynamics.setSampleTime(Calendar.getInstance().getTimeInMillis());
				vDynamics.setVehicleSpeed(12);
				updateReq.setVehicleDynamics(vDynamics);
			}
		}
		try {
			String jSON = mapper.writeValueAsString(updateReq);
//			reporter.reportProgress("Sending update priority request: " + jSON);
			Accessor.sendMessage(jSON);
		} catch (JsonProcessingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
	}

	public boolean isAuthenticated() {
		return isAuthenticated;
	}

	@Override
	public void registerForIntersectionGeometryVersionChange() {
		/*
		IntersectionGeometryChangeMonitorRequest req = new IntersectionGeometryChangeMonitorRequest();
		req.setRequestId(1000);
		try {
			String jSON = req.toJSON();
			reporter.reportProgress("Sending IntersectionGeometryChangeMonitorRequest: " + jSON);
			Accessor.sendMessage(jSON);
		} catch (JsonProcessingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

		*/
	}
	
	@Override
	public void registerForConfigurationChange() {
		/*
		PriorityConfigurationChangeMonitorRequest req = new PriorityConfigurationChangeMonitorRequest();
		req.setLastUpdateTime(0l);
		req.setRequestId(555);
		try {
			String jSON = req.toJSON();
			reporter.reportProgress("Sending SPEConfigurationChangeMonitorRequest: " + jSON);
			Accessor.sendMessage(jSON);
		} catch (JsonProcessingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		*/
	}

	@Override
	public void init(String URI, IPriorityTracker pTracker) throws URISyntaxException {
		priorityTracker = pTracker;
		Accessor = new SPEWIntegrationHelper(new URI(URI));
		Accessor.setMessageHandler(this);
		requestAuthentication();
	}

	public void disconnect() throws IOException
	{
		Accessor.disconnect();
		isAuthenticated = false;
	}
	
	public void reconnect(String URI) throws URISyntaxException
	{
		Accessor = new SPEWIntegrationHelper(new URI(URI));
		Accessor.setMessageHandler(this);
		requestAuthentication();
	}

	@Override
	public void registerTrip(int requestId, String tripName, int vehicleId, int vehicleType) {
		/*
		Vehicle vehicle = new Vehicle();
		vehicle.setVehicleId(vehicleId);
		vehicle.setVehicleType(vehicleType);
		TripRegistrationRequest tReg = new TripRegistrationRequest();
		tReg.setRequestId(requestId);
		tReg.setTripDescription(tripName);
		tReg.setVehicle(vehicle);
		
		
		try
		{
			String jSON = tReg.toJSON();
			reporter.reportProgress("Sending trip registration request " + jSON);
			Accessor.sendMessage(jSON);
		} catch (JsonProcessingException e) 
		{
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		*/
	}

	@Override
	public void requestPriority(int requestId, int tcsNo, int ingressLane,
			int egressLane, int score, long arrivalTime, long tripId) throws JsonProcessingException {
//		reporter.reportProgress("requestPriority called for trip: " + tripId);
		PriorityRequest pRequest = new PriorityRequest();
		pRequest.setTripId(tripId);
		pRequest.setArrivalTime(arrivalTime);
		ArrayList<LaneMovement> laneMovements = new ArrayList<>();
		LaneMovement laneMovement = new LaneMovement();
		laneMovement.setIngressLaneId(ingressLane);
		laneMovement.setEgressLaneId(egressLane);
		laneMovements.add(laneMovement);
		pRequest.setLaneMovements(laneMovements);
		pRequest.setRequestId(requestId);
		pRequest.setScore(score);
		pRequest.setSiteId(tcsNo);
		pRequest.setIntersectionGeometryRevision(0);
		String jSON = mapper.writeValueAsString(pRequest);
//		reporter.reportProgress(TimeTracker.getLocalTime() + " - Sending priority request, time till arrival: " + (arrivalTime - TimeTracker.getLocalTime()) + " millis -  "  + jSON);
		Accessor.sendMessage(jSON);
		
	}


	/*
	@Override
	public void issueRouteRequest(int requestId, String routeId, int routeUsage, List<RoutePoint> route) throws JsonProcessingException {
		RouteRequest routeRequest = new RouteRequest();
		Route sRoute = new Route();
		sRoute.setRouteId(routeId);
		sRoute.setUsage(routeUsage);
		List<PathPoint> sPath = new ArrayList<>();
		for (RoutePoint rPoint : route)
		{
			PathPoint sPoint = new PathPoint();
			Location loc = new Location();
			loc.setLat((double) rPoint.getLat());
			loc.setLon((double) rPoint.getLng());
			loc.setZ(0);
			sPoint.setCoordinate(loc);
			int pType = rPoint.getPassengerStop() == null ? 0 : 2;
			sPoint.setType(pType);
			sPoint.setPassengerStopId(rPoint.getPassengerStop());
			sPath.add(sPoint);
		}
		sRoute.setPathPoint(sPath);
		routeRequest.setRequestId(requestId);
		routeRequest.setRoute(sRoute);
		
		String jSON = routeRequest.toJSON();
		reporter.reportProgress(TimeTracker.getLocalTime() + " - Sending route request: " + jSON);
		Accessor.sendMessage(jSON);
		
		
	}
	*/


	@Override
	public void issueIntGeometryRequest(int requestId, int siteId, int standard) throws JsonProcessingException {
		/*

		IntersectionGeometryRequest req = new IntersectionGeometryRequest();
		req.setRequestId(requestId);
		req.setSiteId(siteId);
		String jSON = req.toJSON();
		reporter.reportProgress(TimeTracker.getLocalTime() + " - Sending route request: " + jSON);
		Accessor.sendMessage(jSON);
		*/
	}
	

}
