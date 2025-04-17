package com.garmin.garminhealth;

import android.annotation.SuppressLint;

import com.garmin.garminhealth.ui.DataDisplayActivity;

import java.io.Serializable;
import java.util.Calendar;

public class LabGarminData implements Serializable {
    private int heartRate;
//    private int restingHeartRate;
    private int heartRateVariability;
//    private int accelerometer_x;
//    private int accelerometer_y;
//    private int accelerometer_z;
//    private int steps;
//    private int calories_Total;
//    private int calories_Active;
//    private int floors_Climb;
//    private int floors_Descend;
//    private int intensityMinutes_Moderate;
//    private int intensityMinutes_Vigorous;
    private int stressLevel;
    private int SPO2;
//    private int bodyBattery;
    private int respiration;
    private String time;
    private String tag;

    public LabGarminData(){
        this.heartRate = 0;
//        this.restingHeartRate = 0;
        this.heartRateVariability = 0;
//        this.accelerometer_x = 0;
//        this.accelerometer_y = 0;
//        this.accelerometer_z = 0;
//        this.steps = 0;
//        this.calories_Total = 0;
//        this.calories_Active = 0;
//        this.floors_Climb = 0;
//        this.floors_Descend = 0;
//        this.intensityMinutes_Moderate = 0;
//        this.intensityMinutes_Vigorous = 0;
        this.stressLevel = 0;
        this.SPO2 = 0;
//        this.bodyBattery = 0;
        this.respiration = 0;
        this.time = "null";
        this.tag = "null";
    }
    public LabGarminData(int heartRate, int restingHeartRate, int heartRateVariability, int accelerometer_x, int accelerometer_y, int accelerometer_z,
                         int steps, int calories_Total, int calories_Active, int floors_Climb, int floors_Descend,
                         int intensityMinutes_Moderate, int intensityMinutes_Vigorous, int stressLevel, int SPO2, int bodyBattery, int respiration, long Timestamp, String tag)
    {
        this.heartRate = heartRate;
//        this.restingHeartRate = restingHeartRate;
        this.heartRateVariability = heartRateVariability;
//        this.accelerometer_x = accelerometer_x;
//        this.accelerometer_y = accelerometer_y;
//        this.accelerometer_z = accelerometer_z;
//        this.steps = steps;
//        this.calories_Total = calories_Total;
//        this.calories_Active = calories_Active;
//        this.floors_Climb = floors_Climb;
//        this.floors_Descend = floors_Descend;
//        this.intensityMinutes_Moderate = intensityMinutes_Moderate;
//        this.intensityMinutes_Vigorous = intensityMinutes_Vigorous;
        this.stressLevel = stressLevel;
        this.SPO2 = SPO2;
//        this.bodyBattery = bodyBattery;
        this.respiration = respiration;
        this.time = getFormattedXValue(Timestamp);
        this.tag = tag;
    }

    public void UpdateData(String dataType, int[] values, long time, String tag){
        switch (dataType){
            case "heartRate":
                this.heartRate = values[0];
                break;
//            case "restingHeartRate":
//                this.restingHeartRate = values[0];
//                break;
            case "heartRateVariability":
                this.heartRateVariability = values[0];
                break;
//            case "accelerometer":
//                this.accelerometer_x = values[0];
//                this.accelerometer_y = values[1];
//                this.accelerometer_z = values[2];
//                break;
//            case "steps":
//                this.steps = values[0];
//                break;
//            case "calories":
//                this.calories_Total = values[0];
//                this.calories_Active = values[1];
//                break;
//            case "floors":
//                this.floors_Climb = values[0];
//                this.floors_Descend = values[1];
//                break;
//            case "intensityMinutes":
//                this.intensityMinutes_Moderate = values[0];
//                this.intensityMinutes_Vigorous = values[1];
//                break;
            case "stressLevel":
                this.stressLevel = values[0];
                break;
            case "SPO2":
                this.SPO2 = values[0];
                break;
//            case "bodyBattery":
//                this.bodyBattery = values[0];
//                break;
            case "respiration":
                this.respiration = values[0];
                break;
            default:
                break;
        }
        this.time = getFormattedXValue(time);
        this.tag = tag;
    }

    public void WriteData(long time, String tag)
    {
        this.time = getFormattedXValue(time);
        this.tag = tag;
        //Save data in local json.
        DataDisplayActivity.otherDeviceBluetoothManager.writeDataToJson(this);
        //Send data by bluetooth.
        if(DataDisplayActivity.otherDeviceBluetoothManager.connectingDevice)
            DataDisplayActivity.otherDeviceBluetoothManager.sendCustomData(this);
    }

    @SuppressLint("DefaultLocale")
    private String getFormattedXValue(long timestamp)
    {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(timestamp);

        return String.format("%04d-%02d-%02d %02d-%02d-%02d-%03d",
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH),
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                calendar.get(Calendar.SECOND),
                calendar.get(Calendar.MILLISECOND));
    }
}
