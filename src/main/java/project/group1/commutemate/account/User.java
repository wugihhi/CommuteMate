package project.group1.commutemate.account;

import java.time.Instant;
import java.util.Locale;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 190)
    private String email;

    @Column(nullable = false)
    private String password;

    // Kept as the canonical display-name column because rides and requests
    // intentionally store a denormalized display name for fast rendering.
    @Column(nullable = false, length = 120)
    private String fullName;

    @Column(name = "first_name", length = 60)
    private String firstName;

    @Column(name = "last_name", length = 60)
    private String lastName;

    @Column(unique = true, length = 30)
    private String username;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "avatar_present", nullable = false, columnDefinition = "boolean default false")
    private boolean avatarPresent;

    @Column(name = "vehicle_make", length = 40)
    private String vehicleMake;

    @Column(name = "vehicle_model", length = 50)
    private String vehicleModel;

    @Column(name = "vehicle_year")
    private Integer vehicleYear;

    @Column(name = "vehicle_color", length = 30)
    private String vehicleColor;

    @Column(name = "vehicle_plate", length = 12)
    private String vehiclePlate;

    public User() {
    }

    @PrePersist
    @PreUpdate
    void normalizeProfileFields() {
        if (email != null) {
            email = email.trim().toLowerCase(Locale.ROOT);
        }
        if ((firstName == null || firstName.isBlank()) && fullName != null) {
            deriveNamesFromFullName(fullName);
        }
        if (fullName == null || fullName.isBlank()) {
            fullName = String.join(" ", safe(firstName), safe(lastName)).trim();
        }
        if ((username == null || username.isBlank()) && email != null && email.contains("@")) {
            username = email.substring(0, email.indexOf('@')).toLowerCase(Locale.ROOT);
        }
    }

    public Long getId() { return id; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getFullName() {
        if (fullName != null && !fullName.isBlank()) {
            return fullName;
        }
        return String.join(" ", safe(firstName), safe(lastName)).trim();
    }

    public void setFullName(String fullName) {
        this.fullName = fullName == null ? null : fullName.trim();
        deriveNamesFromFullName(this.fullName);
    }

    public String getFirstName() {
        if (firstName != null && !firstName.isBlank()) {
            return firstName;
        }
        deriveNamesFromFullName(fullName);
        return firstName == null ? "" : firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = trimToNull(firstName);
        syncFullName();
    }

    public String getLastName() {
        if (lastName != null && !lastName.isBlank()) {
            return lastName;
        }
        deriveNamesFromFullName(fullName);
        return lastName == null ? "" : lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = trimToNull(lastName);
        syncFullName();
    }

    public void setName(String firstName, String lastName) {
        this.firstName = trimToNull(firstName);
        this.lastName = trimToNull(lastName);
        syncFullName();
    }

    public String getUsername() {
        if (username != null && !username.isBlank()) {
            return username;
        }
        if (email != null && email.contains("@")) {
            return email.substring(0, email.indexOf('@')).toLowerCase(Locale.ROOT);
        }
        return "member";
    }

    public void setUsername(String username) {
        this.username = username == null ? null : username.trim().toLowerCase(Locale.ROOT);
    }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public boolean hasAvatar() { return avatarPresent; }
    public boolean isAvatarPresent() { return avatarPresent; }
    public void setAvatarPresent(boolean avatarPresent) { this.avatarPresent = avatarPresent; }

    public String getVehicleMake() { return vehicleMake; }
    public void setVehicleMake(String vehicleMake) { this.vehicleMake = trimToNull(vehicleMake); }
    public String getVehicleModel() { return vehicleModel; }
    public void setVehicleModel(String vehicleModel) { this.vehicleModel = trimToNull(vehicleModel); }
    public Integer getVehicleYear() { return vehicleYear; }
    public void setVehicleYear(Integer vehicleYear) { this.vehicleYear = vehicleYear; }
    public String getVehicleColor() { return vehicleColor; }
    public void setVehicleColor(String vehicleColor) { this.vehicleColor = trimToNull(vehicleColor); }
    public String getVehiclePlate() { return vehiclePlate; }
    public void setVehiclePlate(String vehiclePlate) {
        this.vehiclePlate = vehiclePlate == null ? null : vehiclePlate.trim().toUpperCase(Locale.ROOT);
    }

    public boolean hasVehicle() {
        return vehicleMake != null && vehicleModel != null;
    }

    private void syncFullName() {
        String joined = String.join(" ", safe(firstName), safe(lastName)).trim();
        if (!joined.isBlank()) {
            fullName = joined;
        }
    }

    private void deriveNamesFromFullName(String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        String[] parts = value.trim().split("\\s+", 2);
        if (firstName == null || firstName.isBlank()) {
            firstName = parts[0];
        }
        if ((lastName == null || lastName.isBlank()) && parts.length > 1) {
            lastName = parts[1];
        }
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
