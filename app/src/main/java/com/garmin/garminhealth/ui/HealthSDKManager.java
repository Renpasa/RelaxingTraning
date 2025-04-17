package com.garmin.garminhealth.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Environment;
import android.util.Log;

import com.garmin.garminhealth.MainActivity;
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

        //String license =  "EoACppbfk71Mz2cjUKTjm6Zii61uYBG6fMzNtlqkmtH+l2yznHmLbn9mN6MwRnlbI+SrWvywImrPpHOMjFnyelpN7yRHYkP04/wDxFPJ9AJtgsnwPz/TblUome77s2R1COvjEFnkd+dV7qK0foaC6ZzqiR31XebjWmDVmfQlpVS4XjPhN5NI+AOy3aj5MlP/COPTHklHKNtyL2U8q+z8+vbCG8fixngGvbVa8MaE3a1Agv2xt7B/fqtZgGZes4iFklV67GgzrA4yjMLSOBZ4hxeRVyHVT5WiqTdfxkuGwgtrW/nUUI2zD9HCE3gfgr/dILhaKuaStApZqtFm/2kqCZTTiBiYmJaorjIiCwECAwQFBgcICQoLKgkBAgMEBQcICQo=";
        String license =  "EoAClZP9y02pfyGW3rRNWrLZpzNP64YSGE2ZqjGyj0wTi+LBCQqPZ+IQ3Puczuxns6Xty5rlmToPsqQFBwQQVcPDmaMV4UOkxAtzf6/8/LOTUbwuZjMIhYAJ00oM9DaRSQ+420KqrPf9YWHOR1ZwiB6jFoL/AYiHZgOSNm+szDycl4IqbeTxfUvuYwDDVlsBVOC0+NSV4nMC706lNieT87/J1vSVQBMDB/qCdyJ9fzXITijNVimsfNimWQb+bM7+wTUr1euv7iM0SIDh0Cup82XXzseSS1gmdbnBU7TeH3EJ2FPvf+cj1cO0g1LkngB5jEkI+ROcJvv0Z+N7x7IUiiJImRiYuLr2yzIiCwECAwQFBgcICQoLKgkBAgMEBQcICQo=";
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
