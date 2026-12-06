package org.example.conversation;

/**
 * Represents a snapshot of the state of the vehicle requesting priority
 * @author ghassanjarjees
 *
 */

public class VehicleDynamics {
	private Integer vehicleSpeed;
	private Location vehicleLocation;
	private Integer noOfOccupants;
	private Long sampleTime;
	private Integer deviation;
	private Integer distance;
	
	public VehicleDynamics() {

	}

	public Integer getVehicleSpeed() {
		return vehicleSpeed;
	}
	public void setVehicleSpeed(Integer vehicleSpeed) {
		this.vehicleSpeed = vehicleSpeed;
	}
	public Location getVehicleLocation() {
		return vehicleLocation;
	}
	public void setVehicleLocation(Location vehicleLocation) {
		this.vehicleLocation = vehicleLocation;
	}
	public Integer getNoOfOccupants() {
		return noOfOccupants;
	}
	public void setNoOfOccupants(Integer noOfOccupants) {
		this.noOfOccupants = noOfOccupants;
	}
	public Long getSampleTime() {
		return sampleTime;
	}
	public void setSampleTime(Long sampleTime) {
		this.sampleTime = sampleTime;
	}
	public Integer getDeviation() {
		return deviation;
	}
	public void setDeviation(Integer deviation) {
		this.deviation = deviation;
	}

	public Integer getDistance() {
		return distance;
	}

	public void setDistance(Integer distance) {
		this.distance = distance;
	}
	
	

}
