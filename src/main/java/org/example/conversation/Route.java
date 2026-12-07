package org.example.conversation;

import java.util.List;

public class Route {
	private List<PathPoint> pathPoint;
	private String routeId;
	private Integer usage;

	public List<PathPoint> getPathPoint() {
		return pathPoint;
	}

	public void setPathPoint(List<PathPoint> pathPoint) {
		this.pathPoint = pathPoint;
	}

	public Integer getUsage() {
		return usage;
	}

	public void setUsage(Integer usage) {
		this.usage = usage;
	}

	public String getRouteId() {
		return routeId;
	}

	public void setRouteId(String routeId) {
		this.routeId = routeId;
	}
	
}
