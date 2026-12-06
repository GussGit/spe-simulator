package org.example.conversation;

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
	Session userSession = null;
	private MessageHandler messageHandler;

	public SPEWIntegrationHelper(URI endpointURI)
	{
        try {
            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            System.out.println(container.getDefaultMaxTextMessageBufferSize());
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
		System.out.println("websocket openend");
		this.userSession = userSession;
	}
	
	
	
	
	@OnClose
	public void onClose(Session userSession, CloseReason reason)
	{
		System.out.println("websocket closed: " + reason.getReasonPhrase());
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
