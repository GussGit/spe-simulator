package org.example.conversation;

import java.util.List;


public class PrioritySite {
	private Integer siteId;
	private Integer intersectionGeometryRevision;
	private List<LaneMovement> laneMovements;
	
	public PrioritySite()
	{
		
	}

	public Integer getSiteId() {
		return siteId;
	}

	public void setSiteId(Integer siteId) {
		this.siteId = siteId;
	}

	public Integer getIntersectionGeometryRevision() {
		return intersectionGeometryRevision;
	}

	public void setIntersectionGeometryRevision(Integer intersectionGeometryRevision) {
		this.intersectionGeometryRevision = intersectionGeometryRevision;
	}

	public List<LaneMovement> getLaneMovements() {
		return laneMovements;
	}

	public void setLaneMovements(List<LaneMovement> laneMovements) {
		this.laneMovements = laneMovements;
	}
	
	

}
