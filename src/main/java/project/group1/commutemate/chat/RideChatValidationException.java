package project.group1.commutemate.chat;
import project.group1.commutemate.ride.RideOperationException;

/** A chat message failed user-input validation. */
public class RideChatValidationException extends RideOperationException {

    public RideChatValidationException(String message) {
        super(message);
    }
}
