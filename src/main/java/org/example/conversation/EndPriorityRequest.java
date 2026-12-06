/**
 * 
 */
package org.example.conversation;

import com.fasterxml.jackson.annotation.JsonRootName;

@JsonRootName(value="EndPriorityRequest")
public class EndPriorityRequest
{
	private Integer requestId;
	private Long priorityId;
	private Integer reason;
	//TODO implement the population of this field (in toSPEMessage) when the SPE.xml is update to include it.
	private VehicleDynamics vehicleDynamics;

	/**
	 * 
	 */
	public EndPriorityRequest()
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
	 * @return the reason
	 */
	public Integer getReason()
	{
		return reason;
	}

	/**
	 * @param reason the reason to set
	 */
	public void setReason(Integer reason)
	{
		this.reason = reason;
	}
	
	

	public VehicleDynamics getVehicleDynamics() {
		return vehicleDynamics;
	}

	public void setVehicleDynamics(VehicleDynamics vehicleDynamics) {
		this.vehicleDynamics = vehicleDynamics;
	}

	
}
