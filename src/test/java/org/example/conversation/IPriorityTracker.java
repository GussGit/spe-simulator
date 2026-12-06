package org.example.conversation;

import java.util.ArrayList;
import java.util.List;

//import au.gov.nsw.rms.its.scats.spe.spew.clientmessages.SPEWIntersectionGeometryResponse;
//import au.gov.nsw.rms.its.scats.spe.spew.clientmessages.SPEWIntersectionGeometryRevision;


public interface IPriorityTracker {
	public void setPriorityId(int clientRequestId, long spePriorityId, int rejectionReason);
	public void setTripId(int clientTripId, long speTripId);
	public void requestEnded(long spePriorityId);
	public void setSPEAccessor(ISPEAccessor speAccessor);
	public void ackReceived(int code, int clientRequestId, long priorityId);
	public void respReceived(int code, long priorityId);
	public void updateRespReceived(int code, long priorityId);
	public void endRespReceived(int code, long priorityId);
//	public void intersectionGeometryRevisionChanged(ArrayList<SPEWIntersectionGeometryRevision> intGeometryRev);
//	public void intersectionGeometryReceived(SPEWIntersectionGeometryResponse intGeometryResp);
//	public void routeResponseReceived(int status, String rId, int rUsage, List<RoutePoint> route);
}
