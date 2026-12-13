package org.example.conversation;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Hashtable;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.fasterxml.jackson.databind.SerializationFeature;

import au.gov.nsw.rms.scats.spatial.intgeometryparsing.SiteMovement;
import au.gov.nsw.rms.scats.spatial.intgeometryparsing.TCSGeometry;

public class TCSite {
	private static final AtomicLong NEXT_PRIORITY_ID = new AtomicLong(Calendar.getInstance().getTimeInMillis());
	//default duration in milliseconds
	private static final int DEFAULT_PRIORITY_DURATION = 10000;
	//default recovery time in milliseconds (2 minutes)
	private static final int DEFAULT_RECOVERY_TIME = 120000;
	
	private static final Hashtable<Long, TCSite> SITES_BY_PRIORITY_ID = new Hashtable<Long, TCSite>();
	
	private int siteNo;
	private TCSGeometry siteGeometry;
	private int geometryRevisionNo = 1;
	private int secondsSinceRequestStart = 0;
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
	private Hashtable<SitePriorityState, PriorityResponseTriggerTask> outstandingPriorityResponses4Site = new Hashtable<SitePriorityState, PriorityResponseTriggerTask>();;;
	
	public TCSite(TCSGeometry siteGeometry) {
		super();
		this.siteGeometry = siteGeometry;
		this.siteNo = siteGeometry.getSiteNo();
		this.geometryRevisionNo = siteGeometry.getGeometryVersionNo();
		//a task that runs every second to assess the progress of requests and update the priority state of the site
		Executors.newSingleThreadScheduledExecutor().scheduleAtFixedRate(new Runnable() {
			
			@Override
			public void run() {
				if (priorityState.get() != SitePriorityState.idle)
				{
					secondsSinceRequestStart++;
					//System.out.println("Assessing priority state of site: " + siteNo + " that is currently in state: " + priorityState);
				
					if (priorityState.get() == SitePriorityState.on_hold)
					{
						if (outstandingPriorityResponses4Site.get(SitePriorityState.on_hold).isResponseSent())
						{
							//change the state from on-hold to waiting-for-activation
							outstandingPriorityResponses4Site.remove(SitePriorityState.on_hold);
							System.out.println(secondsSinceRequestStart + " -- Site: " + siteNo + " was in on_hold state that has expired - checking next state");
							priorityState.set(SitePriorityState.activated_waiting_for_start);
							//check the waiting for activation for expiry too
							if (outstandingPriorityResponses4Site.get(SitePriorityState.activated_waiting_for_start).isResponseSent())
							{
								System.out.println(secondsSinceRequestStart + " -- Site: " + siteNo + " is now in active state (" + outstandingPriorityResponses4Site.get(SitePriorityState.activated_waiting_for_start).getTime2Trigger() + ")");
								priorityState.set(SitePriorityState.started);
								outstandingPriorityResponses4Site.remove(SitePriorityState.activated_waiting_for_start);
							}
							//don't need to go further as the end of the request could not have happened in the last second
						}
					}
					else if (priorityState.get() == SitePriorityState.activated_waiting_for_start)
					{
						if (outstandingPriorityResponses4Site.get(SitePriorityState.activated_waiting_for_start).isResponseSent());
						{
							System.out.println(secondsSinceRequestStart + " -- Site: " + siteNo + " exited the waiting for activation state and entered the start state");
							priorityState.set(SitePriorityState.started);
							outstandingPriorityResponses4Site.remove(SitePriorityState.activated_waiting_for_start);
						}
						//don't need to go further as the end of the request could not have happened in the last second
					}
					else if (priorityState.get() == SitePriorityState.started)
					{
						if (outstandingPriorityResponses4Site.get(SitePriorityState.started).isResponseSent())
						{
							System.out.println(secondsSinceRequestStart + " -- Site: " + siteNo + " exited the waiting for activation state and entered the active state");
							PriorityResponseTriggerTask task = outstandingPriorityResponses4Site.remove(SitePriorityState.started);
							//remove the link between the site and this priority request
							SITES_BY_PRIORITY_ID.remove(task.getPriorityId());
							priorityState.set(SitePriorityState.ended_in_recovery);
						}
						else
						{
							System.out.println(secondsSinceRequestStart + " -- Site: " + siteNo + " request still on");
						}
					}
					else if (priorityState.get() == SitePriorityState.ended_in_recovery)
					{
						if (Calendar.getInstance().getTimeInMillis() > recoveryEndTime)
						{
							System.out.println(secondsSinceRequestStart + " -- Site: " + siteNo + " finished recovery interval and is now idle waiting for requests");
							priorityState.set(SitePriorityState.idle);
							secondsSinceRequestStart = 0;
						}
					}
					//System.out.println("Finished assessment of site: " + siteNo + " - current state: " + priorityState);
				}
				
			}
		}, 1, 1, TimeUnit.SECONDS);
		
		
	}
	
	private UpdatePriorityResponseStatusCode assessUpdatePriorityRequest(UpdatePriorityRequest upr)
	{
    	long now = Calendar.getInstance().getTimeInMillis();
    	if (upr.getArrivalTime() < now)
    	{
    		return UpdatePriorityResponseStatusCode.ARRIVAL_TIME_TOO_DISTANT;
    	}
    	else if (upr.getArrivalTime() > (now + 60000)) 
    	{
    		return UpdatePriorityResponseStatusCode.ARRIVAL_TIME_TOO_DISTANT;
    	}
    	else
    	{
    		return UpdatePriorityResponseStatusCode.OK;
    	}
	}

    private PriorityAcknowledgementStatusCode assessPriorityRequest(PriorityRequest priorityRequest)
    {
    	long now = Calendar.getInstance().getTimeInMillis();
    	SiteMovement mov = siteGeometry.getSiteMovement(priorityRequest.getLaneMovements().get(0).getIngressLaneId(), priorityRequest.getLaneMovements().get(0).getEgressLaneId());
    	if (mov == null)
    	{
    		return PriorityAcknowledgementStatusCode.INVALID_MOVEMENT;
    	}
    	else if (priorityRequest.getIntersectionGeometryRevision() != geometryRevisionNo)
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
    	System.out.println("Received priority request at site: " + siteNo + ", current priority state: " + priorityState.get());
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
		    		PriorityResponseTriggerTask wfaT = new PriorityResponseTriggerTask(priorityId, 1, wfa, now + 60);
		    		outstandingPriorityResponses4Site.put(SitePriorityState.activated_waiting_for_start, wfaT);
	    			priorityState.set(SitePriorityState.activated_waiting_for_start);
	    		}
	    		else
	    		{
	    			//resp1 can wait
	    			int delay = (int) (pr.getArrivalTime() - now - 5000);
	    			System.out.println("Time to response 1: " + delay);
	    			ScheduledFuture<?> oh = scheduler.schedulePriorityResponse(session, resp1, delay);
		    		PriorityResponseTriggerTask ohT = new PriorityResponseTriggerTask(priorityId, 1, oh, now + delay);
	    			outstandingPriorityResponses4Site.put(SitePriorityState.on_hold, ohT);
	    			//we'll set the priorityState later if an update of the same request arrives or another complementary request arrives
	    			priorityState.set(SitePriorityState.on_hold);
	    		}
    			//now we need to work out the presumed start time and end time
    			int time2Activation = pr.getArrivalTime() - now < 3000 ? 1000 : (int)( pr.getArrivalTime() - now - 2920);
    			System.out.println("Time to response 2: " + time2Activation);
    			//the green cannot start immediately, so we'll schedule activation - the initial duration is set to 10seconds 
	    		PriorityResponse resp2 = new PriorityResponse(priorityId, 2, now + time2Activation + DEFAULT_PRIORITY_DURATION, -1, -1);
	    		//we're going to delay it by 60 millis (50 + 10) to ensure the acknowledgement and resp0 are sent first
	    		ScheduledFuture<?> act = scheduler.schedulePriorityResponse(session, resp2, time2Activation);
	    		PriorityResponseTriggerTask actT = new PriorityResponseTriggerTask(priorityId, 2, act, now + time2Activation);
	    		outstandingPriorityResponses4Site.put(SitePriorityState.activated_waiting_for_start, actT);
//	    		outstandingPriorityResponses4Site.put(SitePriorityState.waiting_for_activation, new ArrayList<>());
//	    		outstandingPriorityResponses4Site.get(waiting_for_activation).add(resp6);
	    		//and finally, schedule the end response
		    	PriorityResponse resp6 = new PriorityResponse(priorityId, 6, null, null, null);
    			System.out.println("Time to response 6: " + (time2Activation + DEFAULT_PRIORITY_DURATION));

		    	ScheduledFuture<?> end = scheduler.schedulePriorityResponse(session, resp6, time2Activation + 10000);
	    		PriorityResponseTriggerTask endT = new PriorityResponseTriggerTask(priorityId, 6, end, now + time2Activation + 10000);
		    	outstandingPriorityResponses4Site.put(SitePriorityState.started, endT);
		    	
		    	recoveryEndTime = now + time2Activation + DEFAULT_PRIORITY_DURATION + DEFAULT_RECOVERY_TIME;
	    		break;
	    	}
	    	case on_hold:
	    	{
	    		scheduler.schedulePriorityResponse(session, new PriorityResponse(priorityId, PriorityResponseStateCode.REJECTED_PRIORITYINPROGRESS.ordinal(), -1l, -1, -1), 50);
	    		break;
	    	}
	    	case activated_waiting_for_start:
	    	{
	    		scheduler.schedulePriorityResponse(session, new PriorityResponse(priorityId, PriorityResponseStateCode.REJECTED_PRIORITYINPROGRESS.ordinal(), -1l, -1, -1), 50);
	    		break;
	    	}
	    	case started:
	    	{
	    		scheduler.schedulePriorityResponse(session, new PriorityResponse(priorityId, PriorityResponseStateCode.REJECTED_PRIORITYINPROGRESS.ordinal(), -1l, -1, -1), 50);
	    		break;
	    	}
	    	case ended_in_recovery:
	    	{
	    		scheduler.schedulePriorityResponse(session, new PriorityResponse(priorityId, PriorityResponseStateCode.REJECTED_RECOVERYPERIOD.ordinal(), -1l, -1, -1), 50);
	    		break;
	    	}
    	}
    	
    }
    
    public PriorityResponse processEndPriorityRequest(Session session, EndPriorityRequest epr, IResponseScheduler scheduler)
    {
    	PriorityResponse cancelResp = new PriorityResponse(epr.getPriorityId(), 5, Calendar.getInstance().getTimeInMillis(), -1, 120000);
    	
    	System.out.println("Processing EndPriorityRequest for priority request: " + epr.getPriorityId() + " - current state at site: " + siteNo + " is: " + priorityState);
    	
    	if (priorityState.get() != SitePriorityState.ended_in_recovery)
    	{
    		//if in on-hold cancel 1,2, and delay 6
    		if (priorityState.get() == SitePriorityState.on_hold)
    		{
    			if (!outstandingPriorityResponses4Site.get(SitePriorityState.on_hold).isResponseSent())
    			{
    				//cancel 1 and 2
    				System.out.println("Priority response for activation (state = 1) is not sent yet, cancel it and the one after (state = 2)");
    				outstandingPriorityResponses4Site.get(SitePriorityState.on_hold).cancelTask();
    				outstandingPriorityResponses4Site.get(SitePriorityState.activated_waiting_for_start).cancelTask();
    			}
    			else
    			{
    				//cancel 2 only
    				System.out.println("Cancelling response 2 only");
    				outstandingPriorityResponses4Site.get(SitePriorityState.activated_waiting_for_start).cancelTask();
    			}
    		}
    		else if (priorityState.get() == SitePriorityState.activated_waiting_for_start)
    		{
    			//1 is sent already, check if 2 is sent and, if not, cancel it
    			if (!outstandingPriorityResponses4Site.get(SitePriorityState.activated_waiting_for_start).isResponseSent())
    			{
    				System.out.println("Cancelling task to send response 2");
    				outstandingPriorityResponses4Site.get(SitePriorityState.activated_waiting_for_start).cancelTask();
    			}
    		}
    		else
    		{
    			//2 is sent, just need to reschedule 6
    			
    		}
    		outstandingPriorityResponses4Site.get(SitePriorityState.started).cancelTask();
    		PriorityResponse endResp = new PriorityResponse(epr.getPriorityId(), 6, Calendar.getInstance().getTimeInMillis(), -1, 120000);
    		//we'll give it 50ms to ensure the end priority response is sent first.
    		ScheduledFuture<?> s = scheduler.schedulePriorityResponse(session, endResp, 50);
    		outstandingPriorityResponses4Site.put(SitePriorityState.started, new PriorityResponseTriggerTask(epr.getPriorityId(), 6, s, Calendar.getInstance().getTimeInMillis() + 50));
    	}
    	return cancelResp;
		/*
    	if (priorityState.get() == SitePriorityState.activated_waiting_for_start || priorityState.get() == SitePriorityState.started)
    	{
    		if (!outstandingPriorityResponses4Site.get(SitePriorityState.activated_waiting_for_start).isResponseSent())
    		{
    			System.out.println("Will cancel state 2 and speed up state 6");
    			outstandingPriorityResponses4Site.remove(SitePriorityState.activated_waiting_for_start).cancelTask();
    		}
    		
    	}
    	*/
    }
	

	public PriorityAcknowledgement processPriorityRequest(Session session, PriorityRequest pRequest, IResponseScheduler scheduler)
	{
		PriorityAcknowledgementStatusCode initialAssessment = assessPriorityRequest(pRequest);
		if (initialAssessment == PriorityAcknowledgementStatusCode.OK)
		{
			long assignedPriorityRequest = NEXT_PRIORITY_ID.getAndIncrement();
			SITES_BY_PRIORITY_ID.put(assignedPriorityRequest, this);
			proceedWithPriorityRequest(session, pRequest, assignedPriorityRequest, scheduler);
			//PriorityResponse resp = new PriorityResponse(assignedPriorityRequest, PriorityResponseStateCode.REJECTED_PRIORITYDISABLED.ordinal(), -1l, -1, -1);
			//scheduler.schedulePriorityResponse(session, resp, 100);
			return new PriorityAcknowledgement(pRequest.getRequestId(), initialAssessment.ordinal(), assignedPriorityRequest);
		}
		return new PriorityAcknowledgement(pRequest.getRequestId(), initialAssessment.ordinal(), -1l);
	}
	
	public UpdatePriorityResponse processUpdatePriorityRequest(Session session, UpdatePriorityRequest upr, IResponseScheduler scheduler)
	{
		UpdatePriorityResponse uResp = new UpdatePriorityResponse();
		uResp.setRequestId(upr.getRequestId());
		UpdatePriorityResponseStatusCode state = assessUpdatePriorityRequest(upr);
		if (state == UpdatePriorityResponseStatusCode.OK)
		{
			//start processing
			PriorityResponseTriggerTask endActivation = outstandingPriorityResponses4Site.get(SitePriorityState.started);
			if (endActivation != null && !endActivation.isResponseSent())
			{
				//the 3000 below is to account for the request to be triggered 3 seconds before arrival
				long diff = (upr.getArrivalTime() + DEFAULT_PRIORITY_DURATION - 3000) - endActivation.getTriggerTime();
				if (diff > 0)
				{
					System.out.println("The vehicle will arrive: " + diff + " milliseconds later than previously reported - will extend the duration by the same amount");
					long now = Calendar.getInstance().getTimeInMillis();
					long currentDelay = endActivation.getTriggerTime() - now;
					System.out.println(secondsSinceRequestStart + " -- Current delay to trigger end: " + currentDelay + ", cancelling current task and triggering new one with delay: " + (currentDelay + diff) + " millis");
					if (endActivation.cancelTask())
					{
						PriorityResponse endResponse = new PriorityResponse(upr.getPriorityId(), PriorityResponseStateCode.COMPLETE.ordinal(), now + (currentDelay + diff), -1, 120000);
						ScheduledFuture<?> eResp = scheduler.schedulePriorityResponse(session, endResponse, (int)(currentDelay + diff));
						PriorityResponseTriggerTask eRespT = new PriorityResponseTriggerTask(upr.getPriorityId(), state.ordinal(), eResp, now + currentDelay); 
						outstandingPriorityResponses4Site.put(SitePriorityState.started, eRespT);
					}
					else
					{
						System.out.println("Priority request: " + upr.getPriorityId() + " already declared finished - should not happen");
					}
				}
				else
				{
					System.out.println("New arrival time: " + upr.getArrivalTime() + " is earlier than original arrival time: " + (endActivation.getTriggerTime() - 10000) + " - no need to do anything");
				}
			}
			else
			{
				//the end response is either not there (null) or it has already been sent - should not happen
				System.out.println("Should not get here");
			}
		}
		uResp.setStatus(state.ordinal());
		return uResp;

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


	public static TCSite getSiteByPriorityId(long priorityId)
	{
		return SITES_BY_PRIORITY_ID.get(priorityId);
	}

}

