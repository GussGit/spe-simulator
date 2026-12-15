package org.example.conversation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;



import javax.websocket.ClientEndpoint;
import javax.websocket.CloseReason;
import javax.websocket.ContainerProvider;
import javax.websocket.OnClose;
import javax.websocket.OnMessage;
import javax.websocket.OnOpen;
import javax.websocket.Session;
import javax.websocket.WebSocketContainer;


@ClientEndpoint
public class SPEWIntegrationHelper
{
	private static final Logger LOGGER = LoggerFactory.getLogger(SPEWIntegrationHelper.class);
	Session userSession = null;
	private MessageHandler messageHandler;

	public SPEWIntegrationHelper(URI endpointURI)
	{
        try {
            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            LOGGER.debug("Default WebSocket text buffer size: {} bytes", container.getDefaultMaxTextMessageBufferSize());
            container.setDefaultMaxTextMessageBufferSize(262144);
            container.setDefaultMaxBinaryMessageBufferSize(262144);
            container.connectToServer(this, endpointURI);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
	}

	protected Session getWSSession()
	{
		return userSession;
	}
	
	@OnOpen
	public void onOpen(Session userSession)
	{
		LOGGER.info("WebSocket connection opened");
		this.userSession = userSession;
	}
	
	
	
	
	@OnClose
	public void onClose(Session userSession, CloseReason reason)
	{
		LOGGER.info("WebSocket connection closed: {}", reason.getReasonPhrase());
		this.userSession = null;
	}
	
	@OnMessage
	public void onMessage(String message)
	{
		if(messageHandler != null)
		{
			messageHandler.handleMessage(message);
		}
	}
	
	public void setMessageHandler(MessageHandler mh)
	{
		messageHandler = mh;
	}
	
	public void sendMessage(String message)
	{
		userSession.getAsyncRemote().sendText(message);
	}
	
	public static interface MessageHandler
	{
		public void handleMessage(String message);
	}
	
	public void disconnect() throws IOException
	{	
		userSession.close();
	}
	
	public void reconnect(String spewURI)
	{
		
	}
	
 
}
