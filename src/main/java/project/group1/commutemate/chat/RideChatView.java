package project.group1.commutemate.chat;

import java.util.List;
import project.group1.commutemate.ride.Ride;

/** Ride conversation data for an authorized participant. */
public record RideChatView(Ride ride, List<RideMessageView> messages, boolean owner) {

    public RideChatView {
        messages = List.copyOf(messages);
    }
}
