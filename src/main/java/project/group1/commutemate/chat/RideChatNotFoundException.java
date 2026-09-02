package project.group1.commutemate.chat;
import project.group1.commutemate.ride.RideOperationException;

/** The requested ride conversation does not exist. */
public class RideChatNotFoundException extends RideOperationException {

    public RideChatNotFoundException(String message) {
        super(message);
    }
}
