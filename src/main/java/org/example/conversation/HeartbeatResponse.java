package org.example.conversation;

import com.fasterxml.jackson.annotation.JsonRootName;

@JsonRootName(value="HeartbeatResponse")
public class HeartbeatResponse {
	private int requestId;

	public HeartbeatResponse() {

	}

	public int getRequestId() {
		return requestId;
	}

	public void setRequestId(int requestId) {
		this.requestId = requestId;
	}
}