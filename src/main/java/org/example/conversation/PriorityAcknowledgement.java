package org.example.conversation;

import com.fasterxml.jackson.annotation.JsonRootName;


@JsonRootName(value="PriorityAcknowledgement")
public class PriorityAcknowledgement 
{
	private Integer requestId;
	private Integer status;
	private Long priorityId;

	/**
	 * 
	 */
	public PriorityAcknowledgement()
	{
	}
	
	

	public PriorityAcknowledgement(Integer requestId, Integer status, Long priorityId) {
		super();
		this.requestId = requestId;
		this.status = status;
		this.priorityId = priorityId;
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
	 * @return the status
	 */
	public Integer getStatus()
	{
		return status;
	}

	/**
	 * @param status the status to set
	 */
	public void setStatus(Integer status)
	{
		this.status = status;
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


}
