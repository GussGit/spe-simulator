package org.example.conversation;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Hashtable;
import java.util.List;
import java.util.TreeMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.fasterxml.jackson.databind.SerializationFeature;

public class TCSite {
	private static final AtomicLong NEXT_PRIORITY_ID = new AtomicLong(Calendar.getInstance().getTimeInMillis());
	
	private int siteNo;
	private int geometryRevisionNo = 1;
	
	//private SitePriorityState priorityState = SitePriorityState.idle;
	
	private long currentRequestEndTime = -1;
	private long currentRequestIssueTime = -1;
	private long recoveryEndTime = -1;
	private AtomicReference<SitePriorityState> priorityState = new AtomicReference<>(SitePriorityState.idle);
	/**
	 * this will be used to determine if two requests are complementary (same ingress/egress) or conflicting otherwise
	 */
	private LaneMovement currentPriorityRequestMovement; 
	private static ObjectWriter writer = new ObjectMapper().writer().with(SerializationFeature.WRAP_ROOT_VALUE);
	
	//private TreeMap<Long, List<PriorityResponseScheduledFuture>> pendingPriorityResponses4Site = new TreeMap<>();
	private Hashtable<SitePriorityState, ScheduledFuture<?>> outstandingPriorityResponses4Site = new Hashtable<SitePriorityState, ScheduledFuture<?>>();;;
	
	public TCSite(int siteNo, int geometryRevisionNo) {
		super();
		this.siteNo = siteNo;
		this.geometryRevisionNo = geometryRevisionNo;
		//a task that runs every second to assess the progress of requests and update the priority state of the site
		Executors.newSingleThreadScheduledExecutor().scheduleAtFixedRate(new Runnable() {
			
			@Override
			public void run() {
				if (priorityState.get() != SitePriorityState.idle)
				{
					//System.out.println("Assessing priority state of site: " + siteNo + " that is currently in state: " + priorityState);
				
					if (priorityState.get() == SitePriorityState.on_hold)
					{
						if (outstandingPriorityResponses4Site.get(SitePriorityState.on_hold).isDone())
						{
							//change the state from on-hold to waiting-for-activation
							outstandingPriorityResponses4Site.remove(SitePriorityState.on_hold);
							System.out.println("Site: " + siteNo + " was in on_hold state that has expired - checking next state");
							priorityState.set(SitePriorityState.waiting_for_activation);
							//check the waiting for activation for expiry too
							if (outstandingPriorityResponses4Site.get(SitePriorityState.waiting_for_activation).isDone());
							{
								System.out.println("Site: " + siteNo + " is now in active state");
								priorityState.set(SitePriorityState.active);
								outstandingPriorityResponses4Site.remove(SitePriorityState.waiting_for_activation);
							}
							//don't need to go further as the end of the request could not have happened in the last second
						}
					}
					else if (priorityState.get() == SitePriorityState.waiting_for_activation)
					{
						if (outstandingPriorityResponses4Site.get(SitePriorityState.waiting_for_activation).isDone());
						{
							System.out.println("Site: " + siteNo + " exited the waiting for activation state and entered the active state");
							priorityState.set(SitePriorityState.active);
							outstandingPriorityResponses4Site.remove(SitePriorityState.waiting_for_activation);
						}
						//don't need to go further as the end of the request could not have happened in the last second
					}
					else if (priorityState.get() == SitePriorityState.active)
					{
						if (outstandingPriorityResponses4Site.get(SitePriorityState.active).isDone())
						{
							System.out.println("Site: " + siteNo + " exited the waiting for activation state and entered the active state");
							outstandingPriorityResponses4Site.remove(SitePriorityState.active);
							priorityState.set(SitePriorityState.in_recovery);
						}
					}
					else if (priorityState.get() == SitePriorityState.in_recovery)
					{
						if (Calendar.getInstance().getTimeInMillis() > recoveryEndTime)
						{
							System.out.println("Site: " + siteNo + " finished recover interval and is now idle waiting for requests");
							priorityState.set(SitePriorityState.idle);
						}
					}
					//System.out.println("Finished assessment of site: " + siteNo + " - current state: " + priorityState);
				}
				
			}
		}, 1, 1, TimeUnit.SECONDS);
		
		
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
    

    private void proceedWithPriorityRequest(Session session, PriorityRequest pr, long priorityId, IResponseScheduler scheduler)
    {
    	long now = Calendar.getInstance().getTimeInMillis();
    	switch (priorityState.get())
    	{
	    	case idle:
	    	{
	    		//1- send state 0 - we don't need scheduled future cached for this
	    		PriorityResponse resp0 = new PriorityResponse(priorityId, 0, -1l, -1, -1);
	    		//we're going to delay it by 50 millis to ensure the acknowledgement is sent first
	    		scheduler.schedulePriorityResponse(session, resp0, 50);
	    		//2- schedule state 1
	    		PriorityResponse resp1 = new PriorityResponse(priorityId, 1, -1l, -1, -1);
	    		System.out.println("Now: " + now + ", arrival:" + pr.getArrivalTime() + ", diff: " + (pr.getArrivalTime() - now));
	    		if (Math.abs(pr.getArrivalTime() - now) <= 5000)
	    		{
	    			//the request needs to be activated now
		    		//we're going to delay it by 60 millis (50 + 10) to ensure the acknowledgement and resp0 are sent first
		    		ScheduledFuture<?> wfa = scheduler.schedulePriorityResponse(session, resp1, 60);
		    		outstandingPriorityResponses4Site.put(SitePriorityState.waiting_for_activation, wfa);
	    			priorityState.set(SitePriorityState.waiting_for_activation);
	    		}
	    		else
	    		{
	    			//resp1 can wait
	    			int delay = (int) (pr.getArrivalTime() - now - 5000);
	    			System.out.println("Time to response 1: " + delay);
	    			ScheduledFuture<?> oh = scheduler.schedulePriorityResponse(session, resp1, delay);
	    			outstandingPriorityResponses4Site.put(SitePriorityState.on_hold, oh);
	    			//we'll set the priorityState later if an update of the same request arrives or another complementary request arrives
	    			priorityState.set(SitePriorityState.on_hold);
	    		}
    			//now we need to work out the presumed start time and end time
    			int time2Activation = pr.getArrivalTime() - now < 3000 ? 1000 : (int)( pr.getArrivalTime() - now - 2920);
    			System.out.println("Time to response 2: " + time2Activation);
    			//the green cannot start immediately, so we'll schedule activation - the initial duration is set to 10seconds 
	    		PriorityResponse resp2 = new PriorityResponse(priorityId, 2, now + time2Activation + 10000, -1, -1);
	    		//we're going to delay it by 60 millis (50 + 10) to ensure the acknowledgement and resp0 are sent first
	    		ScheduledFuture<?> act = scheduler.schedulePriorityResponse(session, resp2, time2Activation);
	    		outstandingPriorityResponses4Site.put(SitePriorityState.waiting_for_activation, act);
//	    		outstandingPriorityResponses4Site.put(SitePriorityState.waiting_for_activation, new ArrayList<>());
//	    		outstandingPriorityResponses4Site.get(waiting_for_activation).add(resp6);
	    		//and finally, schedule the end response
		    	PriorityResponse resp6 = new PriorityResponse(priorityId, 6, null, null, null);
		    	ScheduledFuture<?> end = scheduler.schedulePriorityResponse(session, resp6, time2Activation + 10000);
		    	outstandingPriorityResponses4Site.put(SitePriorityState.active, end);
		    	
		    	recoveryEndTime = now + time2Activation + 10000 + 120000;
	    		break;
	    	}
	    	case on_hold:
	    	{
	    		scheduler.schedulePriorityResponse(session, new PriorityResponse(priorityId, PriorityResponseStateCode.REJECTED_PRIORITYINPROGRESS.ordinal(), -1l, -1, -1), 50);
	    		break;
	    	}
	    	case waiting_for_activation:
	    	{
	    		scheduler.schedulePriorityResponse(session, new PriorityResponse(priorityId, PriorityResponseStateCode.REJECTED_PRIORITYINPROGRESS.ordinal(), -1l, -1, -1), 50);
	    		break;
	    	}
	    	case active:
	    	{
	    		scheduler.schedulePriorityResponse(session, new PriorityResponse(priorityId, PriorityResponseStateCode.REJECTED_PRIORITYINPROGRESS.ordinal(), -1l, -1, -1), 50);
	    		break;
	    	}
	    	case in_recovery:
	    	{
	    		scheduler.schedulePriorityResponse(session, new PriorityResponse(priorityId, PriorityResponseStateCode.REJECTED_RECOVERYPERIOD.ordinal(), -1l, -1, -1), 50);
	    		break;
	    	}
    	}
    	
    }
	

	public PriorityAcknowledgement processPriorityRequest(Session session, PriorityRequest pRequest, IResponseScheduler scheduler)
	{
		PriorityAcknowledgementStatusCode initialAssessment = assessPriorityRequest(pRequest);
		if (initialAssessment == PriorityAcknowledgementStatusCode.OK)
		{
			long assignedPriorityRequest = NEXT_PRIORITY_ID.getAndIncrement();
			proceedWithPriorityRequest(session, pRequest, assignedPriorityRequest, scheduler);
			//PriorityResponse resp = new PriorityResponse(assignedPriorityRequest, PriorityResponseStateCode.REJECTED_PRIORITYDISABLED.ordinal(), -1l, -1, -1);
			//scheduler.schedulePriorityResponse(session, resp, 100);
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
		return priorityState.get();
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

