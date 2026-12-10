package org.example.conversation;

public enum SitePriorityState {
	idle,					//Site is ready for new requests
	on_hold,				//priority request in hold period waiting for activation (send to SCATS)
	waiting_for_activation,	//waiting for SCATS to inform that the requested phase has started					
	active,					//SCATS reported the green to have started
	in_recovery;			//SCATS reported the end of the requested green (the phase could still be in green)
}
