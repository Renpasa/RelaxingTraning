package com.garmin.garminhealth;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.Intent;
import android.util.Log;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.widget.PopupMenu;
import android.widget.Toast;


import com.garmin.garminhealth.ui.DataDisplayActivity;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.util.Calendar;
import java.util.Set;
import java.util.UUID;

public class OtherDeviceBluetoothManager {
    private BluetoothAdapter bluetoothAdapter;
    public String received_message = "nothing happens";
    public String received_tag = "";
    public Boolean connectingDevice = false;
    public Boolean saveData = false;
    private BluetoothDevice connectedDevice;
    private BluetoothSocket outputSocket;
    private OutputStream outputStream;
    private static Activity unityActivity;

    public static void receiveUnityActivity(Activity act) {
        unityActivity = act;
    }

    public void Initialize(){
        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
    }

    public OtherDeviceBluetoothManager() {
        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
    }

    public boolean isBluetoothAvailable() {
        return bluetoothAdapter != null && bluetoothAdapter.isEnabled();
    }

    @SuppressLint("MissingPermission")
    public Set<BluetoothDevice> getBondedDevices() {
        return bluetoothAdapter.getBondedDevices();
    }

    public String getSelectDevice() throws IOException {
        File dir = new File("/storage/emulated/0/Download/GarminCompanionSdk/Settings", "Device.txt");
        if(!dir.exists()){
            return null;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(dir))) {
            StringBuilder stringBuilder = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                stringBuilder.append(line);
            }
            String device = stringBuilder.toString();
            return device;
        } catch (IOException e) {
            Log.d("Garmin Companion SDK", "Get bluetooth device error.");
            return null;
        }
    }

    @SuppressLint("MissingPermission")
    public void connectToDevice(String deviceName) {
        if (outputSocket != null) {
            try {
                outputSocket.close();
            } catch (IOException e) {
                Log.d("Garmin Companion SDK", "Initial output socket error.");
            }
        }

        for (BluetoothDevice device : bluetoothAdapter.getBondedDevices()) {
            if (device.getName() != null && device.getName().equals(deviceName)) {
                connectedDevice = device;
                break;
            }
        }

        if (connectedDevice != null) {
            try {
                UUID uuid = UUID.fromString("00001102-0000-1000-8000-00805F9B34FB");
                outputSocket = connectedDevice.createRfcommSocketToServiceRecord(uuid);
                outputSocket.connect();
                DataDisplayActivity.otherDeviceBluetoothManager.connectingDevice = true;
                DataDisplayActivity.otherDeviceBluetoothManager.received_tag = "connect";
                outputStream = outputSocket.getOutputStream();
            } catch (IOException e) {
                Log.d("Garmin Companion SDK", "Output socket connect error.");
            }
        }
    }

    public void disconnectFromDevice(){
        if (outputSocket != null) {
            try {
                outputSocket.close();
            } catch (IOException e) {
                Log.d("Garmin Companion SDK", "Output socket close error.");
            }
        }
        outputStream = null;
    }

    //after connect to device, simply call this function to send message
    public void sendCustomData(LabGarminData labGarminData) {
        try {
            Gson gson = new GsonBuilder().create();
            String jsonData = gson.toJson(labGarminData);

            if (outputStream != null) {
                outputStream.write(jsonData.getBytes());
                outputStream.flush();
            }
        } catch (IOException e) {
            Log.d("Garmin Companion SDK", "Output stream write error.");
        }
    }

    public void sendString(String message) {
        try {
            if (outputStream != null) {
                outputStream.write(message.getBytes());
                outputStream.flush();
            }
        } catch (IOException e) {
            Log.d("Garmin Companion SDK", "Output stream write error.");
        }
    }

    public void writeString(String message){
        try {
            String filename = String.format("/storage/emulated/0/Download/GarminCompanionSdk/Files/%s_TestData.json", getTime(DataDisplayActivity.startTime));
            FileWriter writer = new FileWriter(filename, true);
            writer.write(message + "\r\n");
            writer.close();

        } catch (IOException e) {
            Log.d("Garmin Companion SDK", "Write file error.");
        }
    }

    public void writeDataToJson(LabGarminData labGarminData){
        try {
            Gson gson = new GsonBuilder().create();
            String jsonData = gson.toJson(labGarminData);

            String filename = String.format("/storage/emulated/0/Download/GarminCompanionSdk/Files/%s_LabGarminData.json", getTime(DataDisplayActivity.startTime));
            FileWriter writer = new FileWriter(filename, true);
            writer.write(jsonData + "\r\n");
            writer.close();

        } catch (IOException e) {
            Log.d("Garmin Companion SDK", "Write file error.");
        }
    }

    @SuppressLint("DefaultLocale")
    public String getTime(long timeStamp){
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(timeStamp);

        return String.format("%04d%02d%02d %02d-%02d-%02d-%03d",
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH),
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                calendar.get(Calendar.SECOND),
                calendar.get(Calendar.MILLISECOND));
    }
}
