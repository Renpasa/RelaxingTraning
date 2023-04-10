package com.garmin.garminhealth;

import android.Manifest.permission;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.Lifecycle;

import com.garmin.garminhealth.devices.PairedDevicesDialogFragment;
import com.garmin.health.AuthCompletion;
import com.garmin.health.Device;
import com.garmin.health.DeviceManager;
import com.garmin.health.DevicePairedStateListener;
import com.garmin.health.component.HealthSdkActivity;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.SettableFuture;

import java.util.concurrent.ExecutionException;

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
 * Created by jacksoncol on 6/22/17.
 */

public class MainActivity extends HealthSdkActivity
{
    private static final String TAG = "MainActivity";

    private static final String BROADCAST_PERMISSION_SUFFIX =
            ".permission.RECEIVE_BROADCASTS";

    private static final String[] permissions = new String[] {
            permission.WRITE_EXTERNAL_STORAGE,
            permission.READ_CONTACTS,
    };

    private static final String[] ble_permissions = Build.VERSION.SDK_INT >= 31 ? new String[] {
            permission.BLUETOOTH_CONNECT,
            permission.BLUETOOTH_SCAN
    } : new String[]
            {
                    Build.VERSION.SDK_INT >= 29 ?
                            permission.ACCESS_FINE_LOCATION :
                            permission.ACCESS_COARSE_LOCATION, // DYNAMIC LOCATION PERMISSION
            };

    private SettableFuture<Void> mPermissionFuture;

    @SuppressLint("NewApi")
    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);
    }

    private ListenableFuture<Void> setupPermissions()
    {
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
        {
            mPermissionFuture = SettableFuture.create();

            String[] request = concatArrays(
                    permissions,
                    ble_permissions,
                    new String[]{ getApplicationContext().getPackageName() + BROADCAST_PERMISSION_SUFFIX });

            requestPermissions(request, REQUEST_PERMISSIONS);

            return mPermissionFuture;
        }

        return Futures.immediateFuture(null);
    }

    private static final int REQUEST_PERMISSIONS = 1;

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults)
    {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if(requestCode == REQUEST_PERMISSIONS)
        {
            if(grantResults.length > 0)
            {
                SettableFuture<Void> permissionsFuture = mPermissionFuture;

                // Verify that the location services are available.
                if(!verifyLocationServices())
                {
                    Toast.makeText(getApplicationContext(), R.string.loc_service_unavailable, Toast.LENGTH_LONG).show();
                    finishAndRemoveTask();

                    if(permissionsFuture != null) mPermissionFuture.setException(new IllegalStateException("Location services not available."));
                }
                else
                {
                    if(permissionsFuture != null) mPermissionFuture.set(null);
                }
            }
        }
    }

    /**
     * Checks if the location permissions are enabled or not.
     *
     * @return true if permissions are available.
     */
    private boolean verifyPermissions()
    {
        boolean permissionsCondition = true;

        for(String permission : permissions)
        {
            permissionsCondition &= (checkCallingOrSelfPermission(permission) == PackageManager.PERMISSION_GRANTED);
        }

        permissionsCondition &= (checkCallingOrSelfPermission(getApplicationContext().getPackageName()+BROADCAST_PERMISSION_SUFFIX) == PackageManager.PERMISSION_GRANTED);

        /*SERVICE_INIT*/ Log.d("ServiceInit", getClass().getSimpleName()+"::onStop()");

        return permissionsCondition;
    }

    /**
     * Checks if the location services are enabled or not.
     *
     * @return true if services are available.
     */
    private boolean verifyLocationServices()
    {
        LocationManager locationManager = (LocationManager)getSystemService(Context.LOCATION_SERVICE);

        return locationManager != null && (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) || locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER));
    }

    /**
     * Transitions to the fragment, which displays the paired devices
     */
    @MainThread
    private void connectedDevicesTransition()
    {
        DeviceManager.getDeviceManager().addPairedStateListener(new SetupListener(getApplicationContext()));

        PairedDevicesDialogFragment pairedDevicesDialogFragment = new PairedDevicesDialogFragment();

        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction transaction = fragmentManager.beginTransaction();

        transaction.replace(R.id.main_root, pairedDevicesDialogFragment, pairedDevicesDialogFragment.getTag()).commit();
    }

    @Override
    public void onHealthSdkStart()
    {
        /*SERVICE_INIT*/ Log.d("ServiceInit", "MainActivity::onHealthSdkReady()");
        if(getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED))
        {
            connectedDevicesTransition();
        }
    }

    @Override
    public void onHealthSdkStop()
    {
        Log.d(TAG, "Garmin Health SDK stopped.");
    }

    @Override
    public void onHealthSdkStartError(Throwable t)
    {
        Toast.makeText(getApplicationContext(), "Health SDK Restart Failed", Toast.LENGTH_LONG).show();
        Log.e(TAG, "Garmin Health restart failed.", t);

        finishAndRemoveTask();
    }

    @Override
    public void onHealthSdkInitializationError(Throwable e)
    {
        Toast.makeText(getApplicationContext(), R.string.initialization_failed, Toast.LENGTH_LONG).show();
        Log.e(TAG, "Garmin Health initialization failed.", e);

        finishAndRemoveTask();
    }

    @Override
    public void onHealthSdkStopError(Throwable t)
    {
        Log.e(TAG, "Garmin Health SDK failed to stop.", t);
    }

    @Override
    public String provideLicenseString()
    {
        return "EoACGsrSWO/W8eo5CdNNUmC3Hze0gClmEAX7is5OJBJmiU7cBV4rZhvbkA4ILzN0KMH5saWYT60xRsDY6+bdIeNg2NBSB0K737dgDH1cI1us3uEoX9FKhttHqg5A7RkxDeAC+tG909HOTmcgd0hEW88A46O/Hm0xTQxBRI3DSrCIyn9zjF3fLqePnO1ddy+oT29GdpDpA205Ho6QMQR+FuG76lIqH+KPT8ScRakzLSqrvzij0ocB7dj+SKoqFSugIi1/QkYR5HSX72mlbGfiHgc0wz/V1ar9Ch0QhmUi5vy6MZ38BCZQEiIOd7YcfP0QQMkENIa/ESKrB2bUi2B2TDd+KRiAqOjiizEiCwECAwQFBgcICQoLKgkBAgMEBQcICQo=";
    }

    @Override
    public Void checkPermissions() throws ExecutionException, InterruptedException
    {
        ListenableFuture<Void> permissionCheck;

        // Check that we have location permissions, required for bluetooth pairing.
        if(!verifyPermissions())
        {
            permissionCheck = setupPermissions();
        }
        else
        {
            permissionCheck = Futures.immediateFuture(null);
        }

        return permissionCheck.get();
    }

    public static class SetupListener implements DevicePairedStateListener
    {
        private final Context mAppContext;

        SetupListener(Context appContext)
        {
            this.mAppContext = appContext.getApplicationContext();
        }

        @Override
        public void onDeviceSetupComplete(@NonNull Device device)
        {
            Toast.makeText(mAppContext, String.format("Setup Complete for %s", device.model()), Toast.LENGTH_LONG).show();
        }

        @Override
        public void onDevicePaired(@NonNull Device device) {}

        @Override
        public void onDeviceUnpaired(@NonNull String macAddress) {}

        @Override
        public boolean onAuthRequested(Device device, AuthCompletion completion)
        {
            if(Looper.myLooper() == null) Looper.prepare();
            Toast.makeText(mAppContext, String.format("Device %s Requesting Authentication.", device.model()), Toast.LENGTH_LONG).show();

            return true;
        }

        @Override
        public void onServiceDisconnected() {}
    }

    public static String[] concatArrays(@NonNull String[]... srcArr)
    {
        int totalSize = 0;
        for(String[] part : srcArr) { totalSize += part.length; }

        String[] results = new String[totalSize];

        int includedSize = 0;
        for(String[] part : srcArr)
        {
            System.arraycopy(part, 0, results, includedSize, part.length);
            includedSize += part.length;
        }

        return results;
    }
}
