package org.example.conversation;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonRootName;

@JsonRootName("AuthenticateRequest")
public final class AuthenticateRequest {
	private Integer requestId;
	private String clientId;
	private String key;
	
	/*
    private final String username;
    private final String password;
	*/
    @JsonCreator
    public AuthenticateRequest(
            @JsonProperty(value = "requestId", required = true) Integer requestId,
            @JsonProperty(value = "clientId", required = true) String clientId,
            @JsonProperty(value = "key", required = true) String key) {
    	this.clientId = clientId;
        this.requestId = requestId;
        this.key = key;
    }

    @JsonProperty("requestId")
    public Integer requestId() {
        return requestId;
    }

    @JsonProperty("clientId")
    public String clientId() {
        return clientId;
    }

    @JsonProperty("key")
    public String key() {
        return key;
    }
}
