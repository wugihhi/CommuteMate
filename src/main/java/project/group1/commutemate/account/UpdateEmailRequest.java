package project.group1.commutemate.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class UpdateEmailRequest {

    @NotBlank(message = "New email is required")
    @Pattern(regexp = "(?i)^[A-Za-z0-9._%+-]+@sfu\\.ca$",
            message = "Use a valid SFU email address")
    private String newEmail;

    @NotBlank(message = "Enter your current password to change email")
    private String currentPassword;

    public String getNewEmail() { return newEmail; }
    public void setNewEmail(String newEmail) { this.newEmail = newEmail; }
    public String getCurrentPassword() { return currentPassword; }
    public void setCurrentPassword(String currentPassword) { this.currentPassword = currentPassword; }
}
