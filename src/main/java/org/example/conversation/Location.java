/**
 * 
 */
package org.example.conversation;

public class Location
{
	private Double lat;
	private Double lon;
	private Integer z;

	/**
	 * @return the lat
	 */
	public Double getLat()
	{
		return lat;
	}

	/**
	 * @param lat the lat to set
	 */
	public void setLat(Double lat)
	{
		this.lat = lat;
	}

	/**
	 * @return the lon
	 */
	public Double getLon()
	{
		return lon;
	}

	/**
	 * @param lon the lon to set
	 */
	public void setLon(Double lon)
	{
		this.lon = lon;
	}

	/**
	 * @return the z
	 */
	public Integer getZ()
	{
		return z;
	}

	/**
	 * @param z the z to set
	 */
	public void setZ(Integer z)
	{
		this.z = z;
	}

	/**
	 * 
	 */
	public Location()
	{
	}

	public Location(Double lat, Double lon, Integer z) {
		super();
		this.lat = lat;
		this.lon = lon;
		this.z = z;
	}
	
	

}
