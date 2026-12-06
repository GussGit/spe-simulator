/**
 * 
 */
package org.example.conversation;

import com.fasterxml.jackson.annotation.JsonRootName;

@JsonRootName(value="UpdatePriorityRequest")
public class UpdatePriorityRequest
{
	private Integer requestId;
	private Long priorityId;
	private Integer score;
	private Long arrivalTime;
	private VehicleDynamics vehicleDynamics;

	/**
	 * 
	 */
	public UpdatePriorityRequest()
	{
	}

	/**
	 * @return the requestId
	 */
	public Integer getRequestId()
	{
		return requestId;
	}

	/**
	 * @param requestId the requestId to set
	 */
	public void setRequestId(Integer requestId)
	{
		this.requestId = requestId;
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
	 * @return the score
	 */
	public Integer getScore()
	{
		return score;
	}

	/**
	 * @param score the score to set
	 */
	public void setScore(Integer score)
	{
		this.score = score;
	}

	/**
	 * @return the arrivalTime
	 */
	public Long getArrivalTime()
	{
		return arrivalTime;
	}

	/**
	 * @param arrivalTime the arrivalTime to set
	 */
	public void setArrivalTime(Long arrivalTime)
	{
		this.arrivalTime = arrivalTime;
	}
	
	

	public VehicleDynamics getVehicleDynamics() {
		return vehicleDynamics;
	}

	public void setVehicleDynamics(VehicleDynamics vehicleDynamics) {
		this.vehicleDynamics = vehicleDynamics;
	}


	
}
