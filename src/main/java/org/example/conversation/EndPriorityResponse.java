/**
 * 
 */
package org.example.conversation;

import com.fasterxml.jackson.annotation.JsonRootName;

@JsonRootName(value="EndPriorityResponse")
public class EndPriorityResponse
{
	private Integer requestId;
	private Integer status;

	/**
	 * 
	 */
	public EndPriorityResponse()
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


}
