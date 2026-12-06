package org.example.conversation;

import java.util.Calendar;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.fasterxml.jackson.databind.SerializationFeature;

public class TCSite {
	private static final AtomicLong NEXT_PRIORITY_ID = new AtomicLong(Calendar.getInstance().getTimeInMillis());
	
	private int siteNo;
	private int geometryRevisionNo = 1;
	
	private SitePriorityState priorityState = SitePriorityState.idle;
	
	private long currentRequestEndTime = -1;
	private long currentRequestIssueTime = -1;
	
	private LaneMovement currentPriorityRequestMovement;
	private static ObjectWriter writer = new ObjectMapper().writer().with(SerializationFeature.WRAP_ROOT_VALUE);
	
	
	public TCSite(int siteNo, int geometryRevisionNo) {
		super();
		this.siteNo = siteNo;
		this.geometryRevisionNo = geometryRevisionNo;
	}

    private PriorityAcknowledgementStatusCode assessPriorityRequest(PriorityRequest priorityRequest)
    {
    	long now = Calendar.getInstance().getTimeInMillis();
    	if (priorityRequest.getIntersectionGeometryRevision() != geometryRevisionNo)
    	{
    		return PriorityAcknowledgementStatusCode.WRONG_INT_GEOM_REVISION;
    	}
    	else if (priorityRequest.getArrivalTime() < now)
    	{
    		return PriorityAcknowledgementStatusCode.ARRIVAL_TIME_TOO_DISTANT;
    	}
    	else if (priorityRequest.getArrivalTime() > (now + 60000)) 
    	{
    		return PriorityAcknowledgementStatusCode.ARRIVAL_TIME_TOO_DISTANT;
    	}
    	else	
    		return PriorityAcknowledgementStatusCode.OK;
    }

	

	public PriorityAcknowledgement processPriorityRequest(Session session, PriorityRequest pRequest, IResponseScheduler scheduler)
	{
		PriorityAcknowledgementStatusCode initialAssessment = assessPriorityRequest(pRequest);
		if (initialAssessment == PriorityAcknowledgementStatusCode.OK)
		{
			long assignedPriorityRequest = NEXT_PRIORITY_ID.getAndIncrement();
			PriorityResponse resp = new PriorityResponse(assignedPriorityRequest, PriorityResponseStateCode.REJECTED_PRIORITYDISABLED.ordinal(), -1l, -1, -1);
			scheduler.schedulePriorityResponse(session, resp, 100);
			return new PriorityAcknowledgement(pRequest.getRequestId(), initialAssessment.ordinal(), assignedPriorityRequest);
		}
		return new PriorityAcknowledgement(pRequest.getRequestId(), initialAssessment.ordinal(), -1l);
	}



	public int getSiteNo() {
		return siteNo;
	}



	public void setSiteNo(int siteNo) {
		this.siteNo = siteNo;
	}



	public int getGeometryRevisionNo() {
		return geometryRevisionNo;
	}



	public void setGeometryRevisionNo(int geometryRevisionNo) {
		this.geometryRevisionNo = geometryRevisionNo;
	}



	public SitePriorityState getPriorityState() {
		return priorityState;
	}



	public void setPriorityState(SitePriorityState priorityState) {
		this.priorityState = priorityState;
	}



	public long getCurrentRequestEndTime() {
		return currentRequestEndTime;
	}



	public void setCurrentRequestEndTime(long currentRequestEndTime) {
		this.currentRequestEndTime = currentRequestEndTime;
	}



	public long getCurrentRequestIssueTime() {
		return currentRequestIssueTime;
	}



	public void setCurrentRequestIssueTime(long currentRequestIssueTime) {
		this.currentRequestIssueTime = currentRequestIssueTime;
	}



	public LaneMovement getCurrentPriorityRequestMovement() {
		return currentPriorityRequestMovement;
	}



	public void setCurrentPriorityRequestMovement(LaneMovement currentPriorityRequestMovement) {
		this.currentPriorityRequestMovement = currentPriorityRequestMovement;
	}



}

