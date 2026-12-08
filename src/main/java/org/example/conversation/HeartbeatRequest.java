package org.example.conversation;

import com.fasterxml.jackson.annotation.JsonRootName;

@JsonRootName(value="HeartbeatRequest")
public class HeartbeatRequest  {

	private Integer requestId;

	public HeartbeatRequest() {

	}

	
	public Integer getRequestId() {
		return requestId;
	}

	public void setRequestId(Integer requestId) {
		this.requestId = requestId;
	}
}