/**
 * 
 */
package org.example.conversation;

import java.util.ArrayList;

import com.fasterxml.jackson.annotation.JsonRootName;

@JsonRootName(value="PriorityRequest")
public class PriorityRequest
{
	private Integer requestId;
	private Long tripId; //Optional, but only if vehicle is specified
	private Vehicle vehicle; //Optional, but only if the trip is specified
	private Integer siteId;
	private Integer intersectionGeometryRevision;
	private ArrayList<LaneMovement> laneMovements;
	private Integer score;
	private Long arrivalTime;
	/**
	 * if specified, it represents the SPE priority id of a request that this request is a "child" to
	 */
	private Long offsetFrom;
	/**
	 * Only relevant if offsetFrom is not null and represents the time (in seconds) to be added to the arrival of the parent request.
	 */
	private Integer offset;
	
	//Optional fields for future use
	//the following class replaces the original fields
	VehicleDynamics vehicleDynamics;
	/*
	private Integer vehicleSpeed;
	private SPEWLocation vehicleLocation;
	private Integer noOfOccupants;
	private Integer distance;
	private Long sampleTime;
	*/
	/**
	 * @param messageContents
	 */
	public PriorityRequest()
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
	 * @return the tripId
	 */
	public Long getTripId()
	{
		return tripId;
	}

	/**
	 * @param tripId the tripId to set
	 */
	public void setTripId(Long tripId)
	{
		this.tripId = tripId;
	}

	/**
	 * @return the vehicle
	 */
	public Vehicle getVehicle()
	{
		return vehicle;
	}

	/**
	 * @param vehicle the vehicle to set
	 */
	public void setVehicle(Vehicle vehicle)
	{
		this.vehicle = vehicle;
	}

	/**
	 * @return the siteId
	 */
	public Integer getSiteId()
	{
		return siteId;
	}

	/**
	 * @param siteId the siteId to set
	 */
	public void setSiteId(Integer siteId)
	{
		this.siteId = siteId;
	}

	/**
	 * @return the intersectionGeometryRevision
	 */
	public Integer getIntersectionGeometryRevision()
	{
		return intersectionGeometryRevision;
	}

	/**
	 * @param intersectionGeometryRevision the intersectionGeometryRevision to set
	 */
	public void setIntersectionGeometryRevision(
			Integer intersectionGeometryRevision)
	{
		this.intersectionGeometryRevision = intersectionGeometryRevision;
	}

	/**
	 * @return the laneMovements
	 */
	public ArrayList<LaneMovement> getLaneMovements()
	{
		return laneMovements;
	}

	/**
	 * @param laneMovements the laneMovements to set
	 */
	public void setLaneMovements(ArrayList<LaneMovement> laneMovements)
	{
		this.laneMovements = laneMovements;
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
	
	
	

	//the following method will not be called actually because the SPE will not pass a priority request to the SPEW

	public Long getOffsetFrom() {
		return offsetFrom;
	}

	public void setOffsetFrom(Long offsetFrom) {
		this.offsetFrom = offsetFrom;
	}

	public Integer getOffset() {
		return offset;
	}

	public void setOffset(Integer offset) {
		this.offset = offset;
	}

	public VehicleDynamics getVehicleDynamics() {
		return vehicleDynamics;
	}

	public void setVehicleDynamics(VehicleDynamics vehicleDynamics) {
		this.vehicleDynamics = vehicleDynamics;
	}


	
}
