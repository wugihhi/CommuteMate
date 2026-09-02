package project.group1.commutemate.account;

/** Lightweight signed-in member view used by shared navigation and controllers. */
public class Profile {

    private String email;
    private String fullName;
    private String username;
    private Role role = Role.RIDER;
    private int points;
    private int ecoScore;
    private boolean avatar;

    public Profile() {
    }

    public Profile(String email, String fullName, Role role, int points, int ecoScore) {
        this(email, fullName, usernameFromEmail(email), role, points, ecoScore, false);
    }

    public Profile(String email, String fullName, String username, Role role,
                   int points, int ecoScore, boolean avatar) {
        this.email = email;
        this.fullName = fullName;
        this.username = username;
        this.role = role;
        this.points = points;
        this.ecoScore = ecoScore;
        this.avatar = avatar;
    }

    public boolean isDriverCapable() { return role == Role.DRIVER; }

    /** Every account remains rider-capable after enabling driver mode. */
    public boolean isRiderCapable() { return true; }

    public String getCapabilityLabel() {
        return isDriverCapable() ? "Rider + Driver" : "Rider";
    }

    public String getInitials() {
        if (fullName == null || fullName.isBlank()) {
            return "?";
        }
        StringBuilder sb = new StringBuilder();
        for (String part : fullName.trim().split("\\s+")) {
            if (!part.isEmpty() && sb.length() < 2) {
                sb.append(Character.toUpperCase(part.charAt(0)));
            }
        }
        return sb.toString();
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getUsername() { return username == null ? usernameFromEmail(email) : username; }
    public void setUsername(String username) { this.username = username; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public int getPoints() { return points; }
    public void setPoints(int points) { this.points = points; }
    public int getEcoScore() { return ecoScore; }
    public void setEcoScore(int ecoScore) { this.ecoScore = ecoScore; }
    public boolean isAvatar() { return avatar; }
    public boolean getHasAvatar() { return avatar; }
    public void setAvatar(boolean avatar) { this.avatar = avatar; }

    private static String usernameFromEmail(String email) {
        if (email == null || !email.contains("@")) {
            return "member";
        }
        return email.substring(0, email.indexOf('@'));
    }
}
