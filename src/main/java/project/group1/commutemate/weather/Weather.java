package project.group1.commutemate.weather;


/** A snapshot of current weather conditions on Burnaby Mountain. */
public record Weather(
        double temperature,     
        String condition,      
        double windSpeed,        
        String windDirection) {  
}
