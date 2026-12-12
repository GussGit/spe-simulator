package org.example.conversation;

public enum EndPriorityResponseStatusCode
{
	OK, INVALID_SESSIONID, INVALID_PRIORITYID;
	
	public static EndPriorityResponseStatusCode fromInt(int statusCode)
	{
		switch (statusCode)
		{
		case 0:
			return OK;
			
		case 1:
			return INVALID_SESSIONID;
			
		case 2:
			return INVALID_PRIORITYID;

		default:
			return OK;
		}
	}
}
