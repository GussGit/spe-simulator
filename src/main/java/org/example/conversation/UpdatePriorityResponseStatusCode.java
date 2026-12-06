/**
 * 
 */
package org.example.conversation;

public enum UpdatePriorityResponseStatusCode
{
	OK, INVALID_SESSIONID, INVALID_PRIORITYID, ARRIVAL_TIME_PASSED, ARRIVAL_TIME_TOO_DISTANT, WRONG_INT_GEOM_REVISION;
	
	public static UpdatePriorityResponseStatusCode fromInt(int statusCode)
	{
		switch (statusCode)
		{
		case 0:
			return OK;
			
		case 1:
			return INVALID_SESSIONID;
			
		case 2:
			return INVALID_PRIORITYID;
			
		case 3:
			return ARRIVAL_TIME_PASSED;
			
		case 4:
			return ARRIVAL_TIME_TOO_DISTANT;
			
		case 5:
			return WRONG_INT_GEOM_REVISION;

		default:
			return OK;
		}
	}
}
