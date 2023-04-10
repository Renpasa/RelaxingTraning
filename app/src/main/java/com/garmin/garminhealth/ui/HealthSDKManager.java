package com.garmin.garminhealth.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Environment;
import android.util.Log;

import com.garmin.health.GarminHealth;
import com.garmin.health.GarminHealthInitializationException;
import com.garmin.health.HealthSDKLogging;
import com.garmin.health.LoggingLevel;
import com.google.common.io.ByteStreams;
import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;

/**
 * Manages Health SDK initialization
 * Created by morajkar on 2/2/2018.
 */

public class HealthSDKManager {
    /**
     * Initializes the health SDK for streaming
     * License should be acquired by contacting Garmin. Each license has restriction on the type of data that can be accessed.
     * @param context
     * @throws GarminHealthInitializationException
     */
    public static ListenableFuture<Boolean> initializeHealthSDK(Context context) throws GarminHealthInitializationException
    {
        if(!GarminHealth.isInitialized())
        {
            HealthSDKLogging.setLoggingLevel(LoggingLevel.VERBOSE);
        }

        // The logs from the last run of the Health SDK will be deleted
        InputStream sdkLogs = HealthSDKLogging.getSDKLogStream(context);

        if(sdkLogs != null)
        {
            @SuppressLint("DefaultLocale")
            String filename = String.format("logs_ending_%d.txt", System.currentTimeMillis());

            try
            {
                String logs = new String(ByteStreams.toByteArray(sdkLogs));
                writeFileOnExternalStorage(context, filename, logs);
            }
            catch(IOException e)
            {
                Log.e("Health SDK", "Failed to write SDK Logs to file.", e);
            }
        }

        String license = "<YOUR_LICENSE_HERE>";
        return GarminHealth.initialize(context, license);
    }

    public static void writeFileOnExternalStorage(Context context, String fileName, String text)
    throws IOException
    {
        File dir;

        if(android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N)
        {
            dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "sdk_logs");
        }
        else
        {
            dir = new File(context.getFilesDir(), "sdk_logs");
        }

        if(!dir.exists())
        {
            dir.mkdir();
        }

        File gpxfile = new File(dir, fileName);
        FileWriter writer = new FileWriter(gpxfile);
        writer.append(text);
        writer.flush();
        writer.close();
    }
}
