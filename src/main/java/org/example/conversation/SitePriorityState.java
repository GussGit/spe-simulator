package org.example.conversation;

public enum SitePriorityState {
	idle,							//Site is ready for new requests
	on_hold,						//priority request in hold period waiting for activation (send to SCATS)
	activated_waiting_for_start,	//waiting for SCATS to inform that the requested phase has started					
	started,							//SCATS reported the green to have started
	ended_in_recovery;					//SCATS reported the end of the requested green (the phase could still be in green)
}
