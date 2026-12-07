package org.example.conversation;

import java.util.ArrayList;

import au.gov.nsw.rms.scats.spatial.intgeometryparsing.PriorityMovement;
import au.gov.nsw.rms.scats.spatial.intgeometryparsing.RoutePoint;

public class PathPoint {
	private Location coordinate;
	private PrioritySite prioritySite;
	private Integer speed;
	private Integer type;
	private String passengerStopId;
	
	
	
	public PathPoint(Location coordinate, String passengerStopId) {
		super();
		this.coordinate = coordinate;
		this.passengerStopId = passengerStopId;
	}
	public PathPoint() {
		super();
		// TODO Auto-generated constructor stub
	}
	public Location getCoordinate() {
		return coordinate;
	}
	public void setCoordinate(Location coordinate) {
		this.coordinate = coordinate;
	}
	public PrioritySite getPrioritySite() {
		return prioritySite;
	}
	public void setPrioritySite(PrioritySite prioritySite) {
		this.prioritySite = prioritySite;
	}
	public Integer getSpeed() {
		return speed;
	}
	public void setSpeed(Integer speed) {
		this.speed = speed;
	}
	public Integer getType() {
		return type;
	}
	public void setType(Integer type) {
		this.type = type;
	}
	public String getPassengerStopId() {
		return passengerStopId;
	}
	public void setPassengerStopId(String passengerStopId) {
		this.passengerStopId = passengerStopId;
	}
	
	public static PathPoint fromRoutePoint(RoutePoint rp)
	{
		PathPoint pp = new PathPoint();
		pp.setCoordinate(new Location(rp.getCoordinates().getLatitude(), rp.getCoordinates().getLongitude(), 0));
		pp.setPassengerStopId(rp.getPassengerStopId());
		if (rp.isTCS())
		{
			pp.setPrioritySite(new PrioritySite());
			pp.getPrioritySite().setSiteId(rp.getTcsNo());
			pp.getPrioritySite().setIntersectionGeometryRevision(rp.getGeometryRevision());
			pp.getPrioritySite().setLaneMovements(new ArrayList<>());
			rp.getMovements().forEach(lm -> {
				LaneMovement mov = new LaneMovement();
				mov.setIngressLaneId(lm.getIngressLane());
				mov.setEgressLaneId(lm.getEgressLane());
				pp.getPrioritySite().getLaneMovements().add(mov);
			});
		}
		return pp;
		
	}
	
}

