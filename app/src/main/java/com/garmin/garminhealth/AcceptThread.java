package com.garmin.garminhealth;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothServerSocket;
import android.bluetooth.BluetoothSocket;
import android.util.Log;

import com.garmin.garminhealth.ui.DataDisplayActivity;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import java.util.UUID;


public class AcceptThread extends Thread{
    private BluetoothAdapter mmAdapter;
    private final BluetoothServerSocket mmServerSocket;
    private UUID MY_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");

    public boolean isBluetoothAvailable() {
        return mmAdapter != null && mmAdapter.isEnabled();
    }

    @SuppressLint("MissingPermission")
    public Set<BluetoothDevice> getBondedDevices() {
        return mmAdapter.getBondedDevices();
    }

    @SuppressLint("MissingPermission")
    public AcceptThread() {
        BluetoothServerSocket tmp = null;
        mmAdapter = BluetoothAdapter.getDefaultAdapter();

        try {
            tmp = mmAdapter.listenUsingRfcommWithServiceRecord("MyBluetoothService", MY_UUID);
        } catch (IOException e) {
            Log.d("Garmin Companion SDK", "Get listener error.");
        }

        mmServerSocket = tmp;
    }

    public void run() {
        BluetoothSocket socket = null;
        byte[] buffer = new byte[1024];
        int bytes;

        while (true && !Thread.interrupted()) {
            try {
                socket = mmServerSocket.accept();
            } catch (IOException e) {
                Log.d("Garmin Companion SDK", "Input socket connection error.");
                break;
            }

            if (socket != null) {
                receiveMessage(socket);
                try {
                    mmServerSocket.close();
                } catch (IOException e) {
                    Log.d("Garmin Companion SDK", "Input socket connection  close error.");
                }
                break;
            }
        }
    }

    private void receiveMessage(BluetoothSocket socket) {
        try {
            InputStream inputStream = socket.getInputStream();
            byte[] buffer = new byte[1024];
            int bytes;

            while ((bytes = inputStream.read(buffer)) != -1) {
                String receivedMessage = new String(buffer, 0, bytes);
                DataDisplayActivity.otherDeviceBluetoothManager.received_message = receivedMessage;
                if(receivedMessage.substring(0, Math.min(receivedMessage.length(), 7)).equals("connect")){
                    //Connect to data receiving device.
                    String device = DataDisplayActivity.otherDeviceBluetoothManager.getSelectDevice();
                    DataDisplayActivity.otherDeviceBluetoothManager.connectToDevice(device);
                }
                else if(receivedMessage.substring(0, Math.min(receivedMessage.length(), 5)).equals("start")){
                    // Check if connect to device first.
                    if(!DataDisplayActivity.otherDeviceBluetoothManager.connectingDevice){
                        String device = DataDisplayActivity.otherDeviceBluetoothManager.getSelectDevice();
                        DataDisplayActivity.otherDeviceBluetoothManager.connectToDevice(device);
                    }
                    //Start saving data.
                    if(!DataDisplayActivity.otherDeviceBluetoothManager.saveData){
                        DataDisplayActivity.otherDeviceBluetoothManager.saveData = true;
                        DataDisplayActivity.StartFixedWriteData();
                    }
                    DataDisplayActivity.otherDeviceBluetoothManager.received_tag = DoSubstring(receivedMessage);
                }
                else if(receivedMessage.substring(0, Math.min(receivedMessage.length(), 4)).equals("stop")){
                    //Stop saving data.
                    if(DataDisplayActivity.otherDeviceBluetoothManager.saveData){
                        DataDisplayActivity.otherDeviceBluetoothManager.saveData = false;
                        DataDisplayActivity.StopFixedWriteData();
                    }
                    DataDisplayActivity.otherDeviceBluetoothManager.received_tag = "stop";
                }
                else if(receivedMessage.substring(0, Math.min(receivedMessage.length(), 10)).equals("disconnect")){
                    DataDisplayActivity.otherDeviceBluetoothManager.connectingDevice = false;
                    DataDisplayActivity.otherDeviceBluetoothManager.received_tag = "disconnect";
                    //Disconnect from data receiving device.
                    DataDisplayActivity.otherDeviceBluetoothManager.disconnectFromDevice();
                }
                else{
                    DataDisplayActivity.otherDeviceBluetoothManager.received_tag = receivedMessage;
                }
                //Continue listening.
                AcceptThread acceptThread = new AcceptThread();
                DataDisplayActivity.currentThread = acceptThread;
                acceptThread.start();
            }
        } catch (IOException e) {
            Log.d("Garmin Companion SDK", "Get input stream error.");
        }
    }
    public void cancel() {
        try {
            mmServerSocket.close();
        } catch (IOException e) {
            Log.d("Garmin Companion SDK", "Socket connection close error.");
        }
    }

    // Divide string by comma.
    private String DoSubstring(String string){
        int indexOfComma = string.indexOf(",");
        return (indexOfComma != -1) ? string.substring(indexOfComma + 1) : string;
    }
}
