package org.example.conversation;

import com.fasterxml.jackson.annotation.JsonRootName;

@JsonRootName(value="RouteResponse")
public class RouteResponse {

	private Integer requestId;
	private Integer status;
	private Route route;
	public Integer getRequestId() {
		return requestId;
	}
	public void setRequestId(Integer requestId) {
		this.requestId = requestId;
	}
	public Integer getStatus() {
		return status;
	}
	public void setStatus(Integer status) {
		this.status = status;
	}
	public Route getRoute() {
		return route;
	}
	public void setRoute(Route route) {
		this.route = route;
	}
}
