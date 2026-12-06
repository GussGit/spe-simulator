package org.example.conversation;

public enum EndPriorityRequestReasonCode
{
	VEHICLE_CROSSED_INTERSECTION, PRIORITY_NO_LONGER_NEEDED, PRIORITY_NO_LONGER_VIABLE;
	
	public static EndPriorityRequestReasonCode fromInt(int reasonCode)
	{
		switch (reasonCode)
		{
		case 0:
			return VEHICLE_CROSSED_INTERSECTION;
			
		case 1:
			return PRIORITY_NO_LONGER_NEEDED;
		case 2:
			return PRIORITY_NO_LONGER_VIABLE;
			
		default:
			return VEHICLE_CROSSED_INTERSECTION;
		}
	}

}
