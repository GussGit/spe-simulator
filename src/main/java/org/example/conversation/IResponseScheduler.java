package org.example.conversation;

import java.util.concurrent.ScheduledFuture;

public interface IResponseScheduler {
	
	public ScheduledFuture<?> schedulePriorityResponse(Session session, PriorityResponse priorityResponse, int delay);

}
