package com.garmin.garminhealth;

import android.annotation.SuppressLint;
import android.app.Application;
import android.content.Context;
import android.os.Environment;
import android.util.Log;

import com.garmin.garminhealth.util.DateUtil;
import com.garmin.health.GarminHealth;
import com.garmin.health.HealthSDKLogging;
import com.garmin.health.LoggingLevel;
import com.google.common.io.ByteStreams;
import com.google.gson.Gson;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.util.Calendar;

/*
 * Copyright (c) 2017 Garmin International. All Rights Reserved.
 * <p></p>
 * This software is the confidential and proprietary information of
 * Garmin International.
 * You shall not disclose such Confidential Information and shall
 * use it only in accordance with the terms of the license agreement
 * you entered into with Garmin International.
 * <p></p>
 * Garmin International MAKES NO REPRESENTATIONS OR WARRANTIES ABOUT THE SUITABILITY OF THE
 * SOFTWARE, EITHER EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
 * PURPOSE, OR NON-INFRINGEMENT. Garmin International SHALL NOT BE LIABLE FOR ANY DAMAGES
 * SUFFERED BY LICENSEE AS A RESULT OF USING, MODIFYING OR DISTRIBUTING
 * THIS SOFTWARE OR ITS DERIVATIVES.
 * <p></p>
 * Created by jacksoncol on 4/26/18.
 */
public class MyApplication extends Application
{

    public void onCreate()
    {
        super.onCreate();

        if(!GarminHealth.isInitialized())
        {
            HealthSDKLogging.setLoggingLevel(LoggingLevel.VERBOSE);
        }

        // The logs from the last run of the Health SDK will be deleted
        InputStream sdkLogs = HealthSDKLogging.getSDKLogStream(this);

        if(sdkLogs != null)
        {
            @SuppressLint("DefaultLocale")
            String filename = String.format("logs_ending_%d.txt", System.currentTimeMillis());

            try
            {
                String logs = new String(ByteStreams.toByteArray(sdkLogs));
                writeFileOnExternalStorage(this, filename, logs);
            }
            catch(IOException e)
            {
                Log.e("Health SDK", "Failed to write SDK Logs to file.", e);
            }
        }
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