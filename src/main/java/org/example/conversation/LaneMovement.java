/**
 * 
 */

package org.example.conversation;

public class LaneMovement
{
	private Integer ingressLaneId;
	private Integer egressLaneId;

	/**
	 * 
	 */
	public LaneMovement()
	{
	}

	/**
	 * @return the ingressLaneId
	 */
	public Integer getIngressLaneId()
	{
		return ingressLaneId;
	}

	/**
	 * @param ingressLaneId the ingressLaneId to set
	 */
	public void setIngressLaneId(Integer ingressLaneId)
	{
		this.ingressLaneId = ingressLaneId;
	}

	/**
	 * @return the egressLaneId
	 */
	public Integer getEgressLaneId()
	{
		return egressLaneId;
	}

	/**
	 * @param egressLaneId the egressLaneId to set
	 */
	public void setEgressLaneId(Integer egressLaneId)
	{
		this.egressLaneId = egressLaneId;
	}
}
