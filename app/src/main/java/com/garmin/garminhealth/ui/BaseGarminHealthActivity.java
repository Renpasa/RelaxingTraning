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
 * Created by johnsongar on 3/8/2017.
 */
package com.garmin.garminhealth.ui;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.garmin.garminhealth.GarminHealthServiceReceiver;
import com.garmin.health.ActivityContextSupplier;
import com.garmin.health.GarminHealth;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListeningExecutorService;
import com.google.common.util.concurrent.MoreExecutors;

import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

public abstract class BaseGarminHealthActivity extends AppCompatActivity
{
    private static final String TAG = BaseGarminHealthActivity.class.getSimpleName();

    private static final GarminHealthServiceReceiver mReceiver = new GarminHealthServiceReceiver();

    private final CopyOnWriteArraySet<SdkReadyListener> mSdkReadyListeners = new CopyOnWriteArraySet<>();

    private final AtomicBoolean mSdkHasStarted = new AtomicBoolean(false);

    private static final ListeningExecutorService EXECUTOR = MoreExecutors.listeningDecorator(Executors.newCachedThreadPool());

    @MainThread
    protected abstract void onHealthSdkReady(boolean success);

    @MainThread
    protected abstract void onHealthSdkStopped(boolean success);

    @MainThread
    protected abstract void onHealthSdkStartError(Throwable t);

    @MainThread
    protected abstract void onHealthSdkInitializationError(Throwable e);

    @MainThread
    protected abstract void onHealthSdkStopError(Throwable t);

    @MainThread
    protected abstract String provideLicenseString();

    @WorkerThread
    protected abstract Void checkPermissions() throws Exception;

    @Override
    protected void onStart()
    {
        if(GarminHealth.isInitialized())
        {
            Futures.addCallback(GarminHealth.restart(this), mStartCallback, ContextCompat.getMainExecutor(this));
        }
        else
        {
            EXECUTOR.submit(this::checkPermissions).addListener(() ->
                    Futures.addCallback(GarminHealth.initialize(this, provideLicenseString()), mInitializeCallback, ContextCompat.getMainExecutor(this)), EXECUTOR);
        }

        setActivityContextSupplier(this);
        registerReceiver(mReceiver, GarminHealthServiceReceiver.INTENT_FILTER);

        super.onStart();
    }

    @Override
    protected void onStop()
    {
        if(GarminHealth.isInitialized())
        {
            Futures.addCallback(GarminHealth.stop(this), mStopCallback, ContextCompat.getMainExecutor(this));
        }

        setActivityContextSupplier(null);
        unregisterReceiver(mReceiver);

        super.onStop();
    }

    public boolean registerSdkReadyListener(SdkReadyListener listener)
    {
        /*SERVICE_INIT*/ Log.d("ServiceInit", "mSdkReadyListeners"+mSdkReadyListeners.toString());
        boolean added = mSdkReadyListeners.add(listener);
        /*SERVICE_INIT*/ Log.d("ServiceInit", "registerSdkReadyListener::added="+added);

        if(added)
        {
            if(mSdkHasStarted.get())
            {
                /*SERVICE_INIT*/ Log.d("ServiceInit", "mSdkHasStarted=true, posting onSdkReady");
                new Handler(getMainLooper()).post(listener::onSdkReady);
            }
        }

        return added;
    }

    public boolean unregisterSdkReadyListener(SdkReadyListener listener)
    {
        return mSdkReadyListeners.remove(listener);
    }

    @MainThread
    private void notifySdkReady(boolean success)
    {
        try
        {
            /*SERVICE_INIT*/ Log.d("ServiceInit", "notifySdkReady");
            onHealthSdkReady(success);

            if(success)
            {
                for(SdkReadyListener listener : mSdkReadyListeners)
                {
                    /*SERVICE_INIT*/ Log.d("ServiceInit", String.format("Posting onSdkReady for listener=[%s]", listener));
                    listener.onSdkReady();
                }
            }
        }
        catch(Throwable throwable)
        {
            Log.e(TAG, "Partner app threw exception while responding to Health SDK Ready callback.", throwable);

            throw throwable;
        }
    }

    private void setActivityContextSupplier(@Nullable Context context)
    {
        GarminHealth.setActivityContextSupplier(new ActivityContextSupplier()
        {
            @Override
            public Context retrieveActivityContext()
            {
                return context;
            }
        });
    }

    {
        mStartCallback = new HealthSdkFutureCallback(this::notifySdkReady, this::onHealthSdkStartError, () -> mSdkHasStarted.set(true));
        mStopCallback = new HealthSdkFutureCallback(this::onHealthSdkStopped, this::onHealthSdkStopError, () -> mSdkHasStarted.set(false));
        mInitializeCallback = new HealthSdkFutureCallback(this::notifySdkReady, this::onHealthSdkInitializationError, () -> mSdkHasStarted.set(true));
    }

    private final HealthSdkFutureCallback mStartCallback;
    private final HealthSdkFutureCallback mInitializeCallback;
    private final HealthSdkFutureCallback mStopCallback;

    private static class HealthSdkFutureCallback implements FutureCallback<Boolean>
    {
        private final Consumer<Boolean> mSuccess;
        private final Consumer<Throwable> mFailure;
        private final Runnable mSdkHasStarted;

        private HealthSdkFutureCallback(Consumer<Boolean> success, Consumer<Throwable> failure,
                                        Runnable sdkHasStarted)
        {
            this.mSuccess = success;
            this.mFailure = failure;
            this.mSdkHasStarted = sdkHasStarted;
        }

        @Override
        public void onSuccess(Boolean result)
        {
            if(Looper.myLooper() == Looper.getMainLooper())
            {
                if(result != null)
                {
                    mSuccess.accept(result);
                    mSdkHasStarted.run();
                }
                else
                {
                    mFailure.accept(new NullPointerException("Result of Health SDK state operations should never be null"));
                }
            }
            else
            {
                new Handler(Looper.getMainLooper()).post(() -> mFailure.accept(new RuntimeException("Failed to send callbacks on MainThread")));
            }
        }

        @Override
        public void onFailure(@NonNull Throwable t)
        {
            if(Looper.myLooper() == Looper.getMainLooper())
            {
                mFailure.accept(t);
            }
            else
            {
                Throwable compoundError = new RuntimeException("Failed to send callbacks on MainThread");
                compoundError.addSuppressed(t);

                new Handler(Looper.getMainLooper()).post(() -> mFailure.accept(compoundError));
            }
        }
    }

    public interface SdkReadyListener
    {
        @MainThread
        void onSdkReady();
    }
}
