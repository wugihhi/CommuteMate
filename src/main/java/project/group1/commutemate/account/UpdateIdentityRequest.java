package project.group1.commutemate.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class UpdateIdentityRequest {

    @NotBlank(message = "First name is required")
    @Size(max = 60, message = "First name must be 60 characters or fewer")
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 60, message = "Last name must be 60 characters or fewer")
    private String lastName;

    @NotBlank(message = "CommuteMate ID is required")
    @Size(min = 2, max = 30, message = "CommuteMate ID must be 2–30 characters")
    @Pattern(regexp = "^[A-Za-z0-9._]+$", message = "Use only letters, numbers, periods, and underscores")
    private String username;

    public UpdateIdentityRequest() {
    }

    public UpdateIdentityRequest(String firstName, String lastName, String username) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.username = username;
    }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
}
