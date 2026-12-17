package org.example.conversation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;



public class SPEClientSimulator {
	private static final Logger LOGGER = LoggerFactory.getLogger(SPEClientSimulator.class);

	public static void main(String[] args) {
		SPEAccessorWeb speAccessor;
		try {
			speAccessor = new SPEAccessorWeb("ws://127.0.0.1:8081/spew", "test-user","test-password");
			int counter = 0;
			while (!speAccessor.isAuthenticated())
			{
				Thread.sleep(1000);
				counter++;
				if (counter >= 2000)
					System.exit(1000);
			}
			
			speAccessor.issueRouteRequest(7, "Test route", 0, createRoute());
			speAccessor.requestPriority(11, 2002, 2, 19, 60, Calendar.getInstance().getTimeInMillis() + 17000, 12345, 1, -1, 2, null, null, null, null);
			speAccessor.issueHeartbeatRequest();
			//wait 10 seconds after which arrival time should be within 7 seconds, then issue and update with arrival in 12 seconds (i.e. 5 seconds after the initial arrival) 
			Thread.sleep(10000);
			LOGGER.info("Issuing an update after the initial priority request expires. Expecting rejection with state?");
			speAccessor.updatePriority(15, -1, 70, Calendar.getInstance().getTimeInMillis() + 12000, null, null);
			//sleeping for 15 seconds and issuing end priority request
			Thread.sleep(15000);
			speAccessor.cancelPriority(17, -1, 0 , null, null);
			System.in.read();
			
		} catch (URISyntaxException | InterruptedException | IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

	}
	
	private static List<PathPoint> createRoute()
	{
		
		List<PathPoint> path = new ArrayList<>();
		path.add(new PathPoint(new Location(-36.865116, 174.766163, 0), "Start"));
		path.add(new PathPoint(new Location(-36.864884, 174.765026, 0), null));
		path.add(new PathPoint(new Location(-36.864661, 174.763888, 0), null));
		path.add(new PathPoint(new Location(-36.864634, 174.763561, 0), "middle"));
		path.add(new PathPoint(new Location(-36.864303, 174.762107, 0), null));
		path.add(new PathPoint(new Location(-36.864067, 174.761405, 0), null));
		path.add(new PathPoint(new Location(-36.863853, 174.761051, 0), null));
		path.add(new PathPoint(new Location(-36.863698, 174.760525, 0), null));
		path.add(new PathPoint(new Location(-36.863462, 174.759393, 0), "end"));
		
		return path;
	}

}
