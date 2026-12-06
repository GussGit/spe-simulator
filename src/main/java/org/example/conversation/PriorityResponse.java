/**
 * 
 */
package org.example.conversation;

import com.fasterxml.jackson.annotation.JsonRootName;


@JsonRootName(value="PriorityResponse")
public class PriorityResponse
{
	private Long priorityId;
	private Integer state;
	private Long endTime;
	private Integer estimatedTimeGain;
	private Integer recoveryTime;
	
	/**
	 * 
	 */
	public PriorityResponse()
	{
	}
	
	

	public PriorityResponse(Long priorityId, Integer state, Long endTime, Integer estimatedTimeGain,
			Integer recoveryTime) {
		super();
		this.priorityId = priorityId;
		this.state = state;
		this.endTime = endTime;
		this.estimatedTimeGain = estimatedTimeGain;
		this.recoveryTime = recoveryTime;
	}



	/**
	 * @return the priorityId
	 */
	public Long getPriorityId()
	{
		return priorityId;
	}

	/**
	 * @param priorityId the priorityId to set
	 */
	public void setPriorityId(Long priorityId)
	{
		this.priorityId = priorityId;
	}

	/**
	 * @return the state
	 */
	public Integer getState()
	{
		return state;
	}

	/**
	 * @param state the state to set
	 */
	public void setState(Integer state)
	{
		this.state = state;
	}

	/**
	 * @return the endTime
	 */
	public Long getEndTime()
	{
		return endTime;
	}

	/**
	 * @param endTime the endTime to set
	 */
	public void setEndTime(Long endTime)
	{
		this.endTime = endTime;
	}

	/**
	 * @return the estimatedTimeGain
	 */
	public Integer getEstimatedTimeGain()
	{
		return estimatedTimeGain;
	}

	/**
	 * @param estimatedTimeGain the estimatedTimeGain to set
	 */
	public void setEstimatedTimeGain(Integer estimatedTimeGain)
	{
		this.estimatedTimeGain = estimatedTimeGain;
	}
	

	public Integer getRecoveryTime() {
		return recoveryTime;
	}

	public void setRecoveryTime(Integer recoveryTime) {
		this.recoveryTime = recoveryTime;
	}

	
}
