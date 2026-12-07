package org.example.conversation;


import com.fasterxml.jackson.annotation.JsonRootName;


@JsonRootName(value="RouteRequest")
public class RouteRequest {
	private Integer requestId;
	private Route route;
	public Integer getRequestId() {
		return requestId;
	}
	
	
	
	public RouteRequest() {
		super();
		// TODO Auto-generated constructor stub
	}

	public RouteRequest(Integer requestId, Route route) {
		super();
		this.requestId = requestId;
		this.route = route;
	}



	public void setRequestId(Integer requestId) {
		this.requestId = requestId;
	}
	public Route getRoute() {
		return route;
	}
	public void setRoute(Route route) {
		this.route = route;
	}
	
	
	
}
