package project.group1.commutemate.account;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class UpdateVehicleRequest {

    @NotBlank(message = "Vehicle make is required")
    @Size(max = 40, message = "Vehicle make must be 40 characters or fewer")
    private String make;

    @NotBlank(message = "Vehicle model is required")
    @Size(max = 50, message = "Vehicle model must be 50 characters or fewer")
    private String model;

    @NotNull(message = "Vehicle year is required")
    @Min(value = 1990, message = "Enter a valid vehicle year")
    @Max(value = 2030, message = "Enter a valid vehicle year")
    private Integer year;

    @NotBlank(message = "Vehicle color is required")
    @Size(max = 30, message = "Vehicle color must be 30 characters or fewer")
    private String color;

    @NotBlank(message = "Licence plate is required")
    @Pattern(regexp = "^[A-Za-z0-9 -]{2,12}$", message = "Enter a valid licence plate")
    private String plate;

    public UpdateVehicleRequest() {
    }

    public UpdateVehicleRequest(String make, String model, Integer year, String color, String plate) {
        this.make = make;
        this.model = model;
        this.year = year;
        this.color = color;
        this.plate = plate;
    }

    public String getMake() { return make; }
    public void setMake(String make) { this.make = make; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public Integer getYear() { return year; }
    public void setYear(Integer year) { this.year = year; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public String getPlate() { return plate; }
    public void setPlate(String plate) { this.plate = plate; }
}
