package org.example.conversation;

import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class PriorityResponseTriggerTask {
	private long priorityId;
	private int responseState;
	ScheduledFuture<?> triggerTask;
	private long triggerTime;
	public PriorityResponseTriggerTask(long priorityId, int responseState, ScheduledFuture<?> triggerTask,
			long triggerTime) {
		super();
		this.priorityId = priorityId;
		this.responseState = responseState;
		this.triggerTask = triggerTask;
		this.triggerTime = triggerTime;
	}
	public long getTriggerTime() {
		return triggerTime;
	}
	public void setTriggerTime(long triggerTime) {
		this.triggerTime = triggerTime;
	}
	public long getPriorityId() {
		return priorityId;
	}
	public int getResponseState() {
		return responseState;
	}
	
	public boolean isResponseSent()
	{
		return triggerTask.isDone();
	}
	
	public boolean cancelTask()
	{
		return triggerTask.cancel(false);
	}
	
	public long getTime2Trigger()
	{
		return triggerTask.getDelay(TimeUnit.MILLISECONDS);
	}

	/**
	 * This is called when the same task is rescheduled for later trigger - it cancels the current task and use and replace it with a new one
	 * @param newTrigger the new shceduled task to trigger the sending of the corresponding priority response
	 * @param extension the time (in milli seconds) beyond the initial request time
	 */
	public boolean resetTaskTrigger(ScheduledFuture<?> newTrigger, int extension)
	{
		if (!triggerTask.isDone() && !triggerTask.isCancelled())
		{
			triggerTask.cancel(false);
			this.triggerTask = newTrigger;
			triggerTime += extension;
			return true;
		}
		return false;
	}
	

}
