package org.example.conversation;

import java.io.IOException;
import java.net.URISyntaxException;
import java.util.Calendar;



public class SPEClientSimulator {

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
			speAccessor.requestPriority(11, 100, 5, 17, 60, Calendar.getInstance().getTimeInMillis() + 17000, 12345, 1, -1, 1, null, null, null, null);
			
			System.in.read();
			
		} catch (URISyntaxException | InterruptedException | IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

	}

}
