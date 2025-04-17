package com.garmin.garminhealth.devices;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.garmin.garminhealth.R;
import com.garmin.garminhealth.adapters.PairedDeviceListAdapter;
import com.garmin.garminhealth.pairing.ScanningDialogFragment;
import com.garmin.garminhealth.ui.DataDisplayActivity;
import com.garmin.garminhealth.util.ConfirmationDialog;
import com.garmin.health.ConnectionState;
import com.garmin.health.Device;
import com.garmin.health.DeviceConnectionStateListener;
import com.garmin.health.DeviceManager;
import com.garmin.health.GarminHealth;
import com.garmin.health.HealthSDKLogging;
import com.garmin.health.SetupState;
import com.garmin.health.bluetooth.FailureCode;
import com.garmin.health.component.HealthSdkFragment;
import com.garmin.health.component.HealthSdkStateListener;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.common.base.Charsets;
import com.google.common.base.Throwables;
import com.google.common.io.ByteSource;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;
import com.google.common.util.concurrent.SettableFuture;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;


/**
 * Shows a list of paired Garmin devices. It also provides a way to perform bluetooth scanning and to add a new device.
 *
 * @author morajkar
 */
public class PairedDevicesDialogFragment extends HealthSdkFragment implements
                                                                DeviceConnectionStateListener,
                                                                HealthSdkStateListener
{
    public static final String DEVICE_ARG = "DEVICE_ARG";
    public final static String DEVICE_ADDRESS_EXTRA = "device.address";

    private PairedDeviceListAdapter mListAdapter;

    private ConfirmationDialog mScanningConfirm;
    private ConfirmationDialog mForgetConfirm;

    private final Set<Device> mDeviceList = new HashSet<>();

    private ListView mPairedDevicesList;


    @Override
    public void onCreate(@Nullable Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);

        mListAdapter = new PairedDeviceListAdapter(getContext(), mDeviceList, new DeviceItemClickListener());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, Bundle savedInstanceState)
    {
        setRetainInstance(true);

        View view = inflater.inflate(R.layout.fragment_paired_devices, container, false);

        TextView mSdkMetadata = view.findViewById(R.id.sdk_metadata);
        String metadata = "Garmin " + GarminHealth.getSDKName() + " SDK " + GarminHealth.getSDKVersion();
        mSdkMetadata.setText(metadata);

        mPairedDevicesList = view.findViewById(R.id.paired_devices_listview);

        //On clicking the paired device, transition to the device sync screen
        mPairedDevicesList.setOnItemClickListener((adapterView, v, i, l) ->
        {
            Device device = (Device)adapterView.getItemAtPosition(i);

            Bundle bundle = new Bundle();
            bundle.putString(DEVICE_ARG, device.address());
            Intent intent = new Intent(PairedDevicesDialogFragment.this.getActivity(), DataDisplayActivity.class);
            intent.putExtra(DEVICE_ADDRESS_EXTRA, device.address());
            startActivity(intent);
        });

        mPairedDevicesList.setOnItemLongClickListener((adapterView, view1, i, l) ->
        {
            Device device = (Device)adapterView.getItemAtPosition(i);

            if(device.connectionState() != ConnectionState.CONNECTED)
            {
                Toast.makeText(getContext(), "Device Not Connected", Toast.LENGTH_SHORT).show();
                return false;
            }

            if(device.setupState() != SetupState.COMPLETE)
            {
                Toast.makeText(getContext(), String.format("Device Setup Incomplete. State = %s", device.setupState()), Toast.LENGTH_SHORT).show();
                return false;
            }

            DeviceDetailDialogFragment frag = new DeviceDetailDialogFragment();
            Bundle args = new Bundle();
            args.putString(DEVICE_ADDRESS_EXTRA, device.address());
            frag.setArguments(args);

            FragmentManager fragmentManager = getActivity().getSupportFragmentManager();
            FragmentTransaction transaction = fragmentManager.beginTransaction();
            transaction.setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN);

            transaction.replace(R.id.main_root, frag, frag.getTag()).addToBackStack(getTag()).commit();

            return true;
        });

        FloatingActionButton mAddDeviceButton = view.findViewById(R.id.add_device_button);
        mAddDeviceButton.setOnClickListener(mAddButtonListener);

        FloatingActionButton mDumpLogsButton = view.findViewById(R.id.dump_logs_button);
        mDumpLogsButton.setOnClickListener(mDumpLogsListener);
        mDumpLogsButton.setOnLongClickListener(mStopAppListener);

        return view;
    }

    @Override
    public void onResume()
    {
        super.onResume();
        ActionBar actionBar = ((AppCompatActivity)requireActivity()).getSupportActionBar();

        if(actionBar != null)
        {
            actionBar.setTitle(R.string.connected_devices_title);
        }
    }

    @Override
    public void onHealthSdkReady()
    {
        /*SERVICE_INIT*/ Log.d("ServiceInit", "PairedDevicesDialogFragment::onSdkReady()");

        DeviceManager.getDeviceManager().addConnectionStateListener(this);

        DeviceManager deviceManager = DeviceManager.getDeviceManager();

        mDeviceList.addAll(Objects.requireNonNull(deviceManager.getPairedDevices()));
        mListAdapter.notifyDataSetChanged();

        // if there are no paired devices, show an alert to begin the device scan
        if(mDeviceList.isEmpty())
        {
            mScanningConfirm = new ConfirmationDialog(requireContext(), getString(R.string.scan_devices_title), getString(R.string.scan_devices_msg), getString(R.string.alert_dialog_ok),
                    getString(R.string.alert_dialog_cancel), new ScanningBeginClickListener());
            mScanningConfirm.show();
        }

        mPairedDevicesList.setAdapter(mListAdapter);
        mListAdapter.notifyDataSetChanged();
    }

    @Override
    public void onHealthSdkReleased()
    {
        DeviceManager.getDeviceManager().removeConnectionStateListener(this);

        mDeviceList.clear();
        mListAdapter.notifyDataSetChanged();

        mPairedDevicesList.setAdapter(null);
        mListAdapter.notifyDataSetChanged();
    }

    @Override
    public void onHealthSdkError(Throwable t)
    {
        Log.d(PairedDevicesDialogFragment.class.getSimpleName(), String.format("onHealthSdkError(t=%s)", Throwables.getStackTraceAsString(t)));
    }

    @Override
    public void onDestroy()
    {
        if(mScanningConfirm != null)
        {
            mScanningConfirm.cancel();
        }

        if(mForgetConfirm != null)
        {
            mForgetConfirm.cancel();
        }

        super.onDestroy();
    }

    private View.OnClickListener mAddButtonListener = view ->
    {
        //Transitions to a new fragment to begin the Bluetooth scanning for the Garmin devices nearby
        ScanningDialogFragment scanningDialogFragment = new ScanningDialogFragment();

        FragmentManager fragmentManager = requireActivity().getSupportFragmentManager();
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        transaction.setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN);

        transaction.replace(R.id.main_root, scanningDialogFragment, scanningDialogFragment.getTag()).addToBackStack(getTag()).commit();
    };

    private final View.OnClickListener mDumpLogsListener = view ->
    {
        ByteSource byteSource = new ByteSource()
        {
            @Override
            public InputStream openStream() throws IOException
            {
                InputStream sdkLogs = HealthSDKLogging.getSDKLogStream(requireContext());

                if(sdkLogs == null) throw new IOException("Failed to generate Health SDK Logs");

                return sdkLogs;
            }
        };

        ListenableFuture<File> file = getPublicFile();

        Futures.addCallback(file, new FutureCallback<File>()
        {
            @Override
            public void onSuccess(@Nullable File result)
            {
                try
                {
                    String text = byteSource.asCharSource(Charsets.UTF_8).read();
                    writeTextData(Objects.requireNonNull(result), text);
                    Toast.makeText(requireContext(), "Health SDK Logs Saved to Downloads", Toast.LENGTH_LONG).show();
                }
                catch(Exception e)
                {
                    onFailure(e);
                }
            }

            @Override
            public void onFailure(@NonNull Throwable t)
            {
                Log.e("Garmin Health SDK", "Couldn't write Health SDK Logs to file.", t);
                Toast.makeText(requireContext(), "Failed to write SDK logs to file... Please Check Logs", Toast.LENGTH_LONG).show();
            }
        }, MoreExecutors.directExecutor());
    };

    private int EXTERNAL_STORAGE_PERMISSION_CODE = 23;

    private final View.OnLongClickListener mStopAppListener = view ->
    {
        try
        {
            Futures.getChecked(GarminHealth.stopService(getContext()), Exception.class);
            Toast.makeText(requireContext(), "Stopping the Health SDK Service and closing sample app.", Toast.LENGTH_LONG).show();

        }
        catch(Exception e)
        {
            Toast.makeText(requireContext(), "Error attempting to stop the Health SDK, closing sample app.", Toast.LENGTH_LONG).show();
        }

        System.exit(0);

        return false;
    };

    @SuppressLint("DefaultLocale")
    private ListenableFuture<File> getPublicFile()
    {
        SettableFuture<File> file = SettableFuture.create();

        // Requesting Permission to access External Storage
        ActivityCompat.requestPermissions(requireActivity(), new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                EXTERNAL_STORAGE_PERMISSION_CODE);
        File folder = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle(R.string.enter_passkey);

        final EditText input = new EditText(getContext());

        builder.setTitle("Enter Log File Name");

        input.setText(String.format("HealthSdkLogs-%d", System.currentTimeMillis()));
        builder.setView(input);

        builder.setPositiveButton(R.string.button_ok, (dialog, which) ->
        {
            String filename = input.getText().toString();

            if(filename.isEmpty())
            {
                file.set(null);
            }
            else
            {
                file.set(new File(folder, filename.concat(".txt")));
            }
        });

        builder.setNegativeButton(R.string.button_cancel, (dialog, which) -> dialog.cancel());

        builder.show();

        return file;
    }

    @Override
    public void onDeviceConnected(@NonNull Device device)
    {
        mListAdapter.notifyDataSetChanged();
    }

    @Override
    public void onDeviceDisconnected(@NonNull Device device)
    {
        mListAdapter.notifyDataSetChanged();
    }

    @Override
    public void onDeviceConnectionFailed(@NonNull Device device, @NonNull FailureCode failure)
    {
        Context context = getContext();

        if(context != null)
        {
            Toast.makeText(getContext(), String.format("Device Connection Failed. [%s]", device.address()), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Listens to scanning begin click
     */
    private class ScanningBeginClickListener implements DialogInterface.OnClickListener
    {
        @Override
        public void onClick(DialogInterface dialogInterface, int i)
        {
            if(i == DialogInterface.BUTTON_POSITIVE)
            {
                ScanningDialogFragment scanningDialogFragment = new ScanningDialogFragment();

                FragmentManager fragmentManager = getActivity().getSupportFragmentManager();
                FragmentTransaction transaction = fragmentManager.beginTransaction();
                transaction.setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN);

                transaction.replace(R.id.main_root, scanningDialogFragment, scanningDialogFragment.getTag()).addToBackStack(getTag()).commit();
            }
        }
    }

    /**
     * Listener to handle the various click actions on device list item.
     */
    private class DeviceItemClickListener implements PairedDeviceListAdapter.OnItemClickListener
    {
        @Override
        public void onForgetDeviceClick(final Device device)
        {
            Log.d(getTag(), "onForgetDeviceClick(device = " + device.friendlyName() + ")");
            mForgetConfirm = new ConfirmationDialog(getContext(), null, getString(R.string.connected_forget_device_message), getString(R.string.button_yes), getString(R.string.button_no),
                    (dialog1, which) ->
                    {
                        if (which == DialogInterface.BUTTON_POSITIVE)
                        {
                            DeviceManager.getDeviceManager().forget(device.address());
                            mListAdapter.removeDevice(device.address());
                        }
                    });
            mForgetConfirm.show();
        }
    }

    private void writeTextData(File file, String data) throws IOException
    {
        FileOutputStream fileOutputStream;

        fileOutputStream = new FileOutputStream(file);
        fileOutputStream.write(data.getBytes());

        try
        {
            fileOutputStream.close();
        }
        catch(IOException e)
        {
            e.printStackTrace();
        }
    }
}
