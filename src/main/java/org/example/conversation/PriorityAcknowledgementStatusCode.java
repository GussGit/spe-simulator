package org.example.conversation;

import java.util.HashMap;
import java.util.Map;




public enum PriorityAcknowledgementStatusCode
{
	OK,							//0
	INVALID_SESSIONID,			//1
	INVALID_SITEID,				//2
	INVALID_MOVEMENT_ID,			//3
	MISSING_TRIP_ID_OR_VEHICLE,	//4
	INVALID_TRIPID,				//5
	INVALID_MOVEMENT,			//6
	INACCURATE_VEH_INFO,			//7
	ARRIVAL_TIME_PASSED,			//8
	ARRIVAL_TIME_TOO_DISTANT,	//9
	WRONG_INT_GEOM_REVISION,		//10
	SITE_STATUS_STALE,			//11
	SERVICE_SHUTTING_DOWN,		//12
	SYSTEM_ERROR,				//13
	UNMATCHED_COUPLED_REQUEST,	//14
	INVALID_OFFSET				//15
	;
	
	private static Map<Integer, PriorityAcknowledgementStatusCode> lookup = null;
	
	public synchronized static PriorityAcknowledgementStatusCode fromInt(int statusCode)
	{
		if (lookup == null) {
			lookup = new HashMap<Integer, PriorityAcknowledgementStatusCode>();
			for (PriorityAcknowledgementStatusCode priorityAcknowledgementStatusCode: values()) {
				lookup.put(priorityAcknowledgementStatusCode.ordinal(), priorityAcknowledgementStatusCode);
			}
		}
		return lookup.get(statusCode);
	}
}
