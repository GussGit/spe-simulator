/**
 * 
 */
package org.example.conversation;

public class Vehicle
{
	private Integer vehicleType;
	private Integer vehicleId;
	private String vin;
	private String registration;
	private String vehicleDescription;

	/**
	 * 
	 */
	public Vehicle()
	{
	}

	/**
	 * @return the vehicleType
	 */
	public Integer getVehicleType()
	{
		return vehicleType;
	}

	/**
	 * @param vehicleType the vehicleType to set
	 */
	public void setVehicleType(Integer vehicleType)
	{
		this.vehicleType = vehicleType;
	}

	/**
	 * @return the vehicleId
	 */
	public Integer getVehicleId()
	{
		return vehicleId;
	}

	/**
	 * @param vehicleId the vehicleId to set
	 */
	public void setVehicleId(Integer vehicleId)
	{
		this.vehicleId = vehicleId;
	}

	/**
	 * @return the vin
	 */
	public String getVin()
	{
		return vin;
	}

	/**
	 * @param vin the vin to set
	 */
	public void setVin(String vin)
	{
		this.vin = vin;
	}

	/**
	 * @return the registration
	 */
	public String getRegistration()
	{
		return registration;
	}

	/**
	 * @param registration the registration to set
	 */
	public void setRegistration(String registration)
	{
		this.registration = registration;
	}

	/**
	 * @return the vehicleDescription
	 */
	public String getVehicleDescription()
	{
		return vehicleDescription;
	}

	/**
	 * @param vehicleDescription the vehicleDescription to set
	 */
	public void setVehicleDescription(String vehicleDescription)
	{
		this.vehicleDescription = vehicleDescription;
	}

}
