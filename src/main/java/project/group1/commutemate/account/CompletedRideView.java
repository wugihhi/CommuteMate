package project.group1.commutemate.account;

public record CompletedRideView(
        Long rideId,
        String from,
        String to,
        String date,
        String time,
        String companion,
        String roleLabel,
        int points) {
}
