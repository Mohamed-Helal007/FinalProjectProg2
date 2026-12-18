package com.hospital.clinical;

public final class VitalSigns {
    private String bloodPressure;
    private int heartRateBpm;
    private double temperatureCelsius;
    private int oxygenSaturation;
    public VitalSigns(String bloodpressure,int heartRate,double temp,int oxygen){
        this.bloodPressure=bloodpressure;
        this.heartRateBpm=heartRate;
        this.oxygenSaturation=oxygen;
        this.temperatureCelsius=temp;
    }
    public String getBloodPressure() {
        return bloodPressure;
    }
    public int getHeartRateBpm() {
        return heartRateBpm;
    }

    public double getTemperatureCelsius() {
        return temperatureCelsius;
    }

    public int getOxygenSaturation() {
        return oxygenSaturation;
    }

    @Override
    public String toString(){
return "Blood Pressure: " + bloodPressure
        + ", Heart Rate: " + heartRateBpm
        + ", Temperature: " + temperatureCelsius
        + ", Oxygen Saturation: " + oxygenSaturation;    }
}
