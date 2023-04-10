package com.garmin.garminhealth

import android.app.AlertDialog
import android.content.Context
import android.content.DialogInterface
import android.os.Bundle
import android.os.Looper
import android.view.View
import android.widget.Toast
import androidx.core.view.WindowCompat
import com.garmin.garminhealth.databinding.ActivityUsbTransferBinding
import com.garmin.garminhealth.ui.HealthSDKManager
import com.garmin.health.DeviceModel
import com.garmin.health.GarminHealth
import com.garmin.health.GarminUsbActivity
import com.garmin.health.usb.GarminUsbDevice
import com.garmin.health.usb.GarminUsbException
import com.google.common.util.concurrent.FutureCallback
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import java.util.function.Consumer

class UsbTransferActivity : GarminUsbActivity() {

    private lateinit var binding: ActivityUsbTransferBinding

    private var pointer : Long? = null
    private var index : Int? = null
    private var size : Int? = null

    private var list : List<GarminUsbDeviceState>? = null

    private val devices: MutableMap<Long, GarminUsbDeviceState> = mutableMapOf()
    private val progressSuppliers: MutableMap<Long, AtomicReference<Consumer<Int?>>> = mutableMapOf()

    init {
        EXECUTOR.execute { if(Looper.myLooper() == null) Looper.prepare() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        super.onCreate(savedInstanceState)

        binding = ActivityUsbTransferBinding.inflate(layoutInflater)

        binding.buttonLeft.setOnClickListener {

            var i = index
            val l = list

            if(i == 0 || i == null || l == null) return@setOnClickListener

            index = (i--)

            val device = l[i]

            pointer = device.device.garminUnitId()

            updateUI()
        }

        binding.buttonLeft.setOnClickListener {

            var i = index
            val s = size
            val l = list

            if(i == null || s == null || l == null || i >= (s - 1)) return@setOnClickListener

            index = (i++)

            val device = l[i]

            pointer = device.device.garminUnitId()

            updateUI()
        }

        setContentView(binding.root)
    }

    override fun onHealthSdkInitRequired() {
        if(!GarminHealth.isInitialized()) {
            try { HealthSDKManager.initializeHealthSDK(this).get() } catch (e: Exception) {}
        } else {
            try { GarminHealth.restart(this).get() } catch (e: Exception) {}
        }
    }

    override fun onStop() {
        super.onStop()
        try { GarminHealth.stop(this).get() } catch (e: Exception) {}
    }

    override fun onTransferStarted(device: GarminUsbDevice) {
        val progress = progressSuppliers[device.garminUnitId()]?.get()

        if(progress != null) {
            progress.accept(TRANSFER_START)
            update()
        }
    }

    override fun onTransferComplete(device: GarminUsbDevice) {
        val progress = progressSuppliers[device.garminUnitId()]?.get()

        if(progress != null) {
            progress.accept(TRANSFER_COMPLETE)
            update()
        }
    }

    override fun onTransferFailed(device: GarminUsbDevice, error: GarminUsbException) {
        val deviceState = devices[device.garminUnitId()]

        if(deviceState != null) {
            deviceState.error.set("Transfer failed, error=[%s]".format(error.message))
            update()
        }
    }

    override fun onTransferProgress(device: GarminUsbDevice, progress: Int?) {
        val prog = progressSuppliers[device.garminUnitId()]?.get()

        if(prog != null) {
            prog.accept(progress)
            update()
        }
    }

    override fun onDeviceDiscovered(
        usbId: Int,
        garminUsbDevice: GarminUsbDevice,
        shouldTransferData: SettableFuture<Boolean>?
    ) {
        val progress = AtomicReference<Consumer<Int?>>(null)

        progressSuppliers[garminUsbDevice.garminUnitId()] = progress
        devices[garminUsbDevice.garminUnitId()] = GarminUsbDeviceState(garminUsbDevice, AtomicBoolean(true), AtomicReference(null), progress)

        update()

        if(shouldTransferData != null) {
            maybeDisconnect(garminUsbDevice.garminUnitId(), shouldTransferData)
            runOnUiThread {
                YesNoDialog(this, "Transfer data from %s device?".format(garminUsbDevice.model().simpleName()), shouldTransferData)
            }
        }
    }

    override fun onDeviceDisconnected(
        usbId: Int,
        garminUsbDevice: GarminUsbDevice,
        awaitReconnect: SettableFuture<Boolean>?
    ) {
        val device = devices[garminUsbDevice.garminUnitId()]

        if(device != null) {
            device.isConnected.set(false)
            update()

            maybeDisconnect(garminUsbDevice.garminUnitId(), awaitReconnect)

            if(awaitReconnect != null) {
                runOnUiThread {
                    YesNoDialog(this, "Device disconnected, wait for reconnection to %s device?".format(garminUsbDevice.model().simpleName()), awaitReconnect)
                }
            }
        }
    }

    override fun onDeviceReconnected(
        usbId: Int,
        garminUsbDevice: GarminUsbDevice,
        shouldTransferData: SettableFuture<Boolean>?
    ) {
        val device = devices[garminUsbDevice.garminUnitId()]

        if(device != null) {
            device.isConnected.set(true)
            update()

            if(shouldTransferData != null) {
                maybeDisconnect(garminUsbDevice.garminUnitId(), shouldTransferData)
                runOnUiThread {
                    YesNoDialog(this, "Continue data transfer from %s device?".format(garminUsbDevice.model().simpleName()), shouldTransferData)
                }
            }
        }
    }

    override fun onDataTransferQueryCancelled(usbId: Int) {
        // NO-OP Implemented in alert dialog.
    }

    override fun onDeviceReconnectQueryCancelled(garminUsbDevice: GarminUsbDevice) {
        // NO-OP Implemented in alert dialog.
    }

    override fun onInvalidDevice(bestGuessName: String, usbId: Int) {
        Looper.myLooper() ?: Looper.prepare()

        Toast.makeText(applicationContext, "Connected device was not valid for USB Transfer, Name=[%s]".format(bestGuessName), Toast.LENGTH_LONG).show()
    }

    override fun onInvalidTransfer(device: GarminUsbDevice) {
        val deviceState = devices[device.garminUnitId()]

        if(deviceState != null) {
            deviceState.error.set("Transfer was invalid, please check license and Garmin device feature support.")
            update()
        }
    }

    override fun onTransferInitFailed(device: GarminUsbDevice, error: GarminUsbException) {
        val deviceState = devices[device.garminUnitId()]

        if(deviceState != null) {
            deviceState.error.set("Transfer failed during initialization, error=[%s]".format(error.message))
            update()
        }
    }

    private fun maybeDisconnect(unitId: Long, future: ListenableFuture<Boolean>?) {
        if(future == null) {
            EXECUTOR.execute{ RemoveDeviceCallback(unitId).onSuccess(false) }
        } else {
            Futures.addCallback(future, RemoveDeviceCallback(unitId), EXECUTOR)
        }
    }

    private fun update() {
        runOnUiThread {
            val l = devices.toList().sortedBy { it.first }.map { it.second }

            this.list = l

            if(pointer == null) {
                if(l.isNotEmpty()) {
                    pointer = l[0].device.garminUnitId()
                }
            }

            if(l.any { pointer == it.device.garminUnitId() }) {
                index = l.indexOfFirst { pointer == it.device.garminUnitId() }
                size = l.size
            } else {
                pointer = null
                index = null
                size = null
            }

            updateUI()
        }
    }

    private fun updateUI() {

        val i = index
        val s = size
        val l = list

        if(i == null || s == null || pointer == null || l == null) return

        val device = l[i]

        binding.deviceName.text = device.device.model().simpleName()
        binding.deviceName.visibility = View.VISIBLE
        binding.usbDeviceImage.setImageResource(DeviceModel.getDeviceImage(device.device.model()))
        binding.usbDeviceImage.alpha = if(device.isConnected.get()) 1.0f else 0.5f
        binding.usbDeviceImage.visibility = View.VISIBLE

        binding.buttonLeft.isEnabled = i > 0
        binding.buttonRight.isEnabled = i < (s - 1)
        binding.navDescription.text = "%d/%d".format((i + 1), s)

        val error = device.error.get()

        if(error != null)
        {
            binding.indeterminateProgress.visibility = View.INVISIBLE
            binding.determinatePrograss.visibility = View.INVISIBLE
            binding.statusDescription.text = error
        }

        list?.forEach { it.progressProvider.set(null) }
        list?.get(i)?.progressProvider?.set(progress)
    }

    private val progress = Consumer<Int?> {
        runOnUiThread {

            when (it) {
                null -> {
                    binding.determinatePrograss.visibility = View.INVISIBLE
                    binding.indeterminateProgress.visibility = View.VISIBLE
                    binding.statusDescription.text = "Syncing..."
                }
                TRANSFER_START -> {
                    binding.determinatePrograss.visibility = View.VISIBLE
                    binding.indeterminateProgress.visibility = View.INVISIBLE
                    binding.statusDescription.text = "Syncing..."
                }
                TRANSFER_COMPLETE -> {
                    binding.determinatePrograss.visibility = View.INVISIBLE
                    binding.indeterminateProgress.visibility = View.INVISIBLE
                    binding.statusDescription.text = "Sync Complete!"
                }
                else -> {
                    binding.determinatePrograss.progress = it
                }
            }
        }
    }

    class YesNoDialog(context: Context, message: String, val result: SettableFuture<Boolean>) : AlertDialog.Builder(context), FutureCallback<Boolean> {

        private var parentDialog: AlertDialog?

        init {
            val listener = FutureClickListener(result)
            setMessage(message).setPositiveButton("Yes", listener).setNegativeButton("No", listener)
            Futures.addCallback(result, this, EXECUTOR)

            if(Looper.myLooper() == null)
            {
                Looper.prepare()
            }

            parentDialog = show()
        }

        class FutureClickListener(val result: SettableFuture<Boolean>) : DialogInterface.OnClickListener {
            override fun onClick(interfac: DialogInterface?, which: Int) {
                when(which) {
                    DialogInterface.BUTTON_POSITIVE -> result.set(true)
                    DialogInterface.BUTTON_NEGATIVE -> result.set(false)
                }

                interfac?.dismiss()
            }
        }

        override fun onSuccess(result: Boolean?) {
            parentDialog?.dismiss()
        }

        override fun onFailure(t: Throwable) {
            parentDialog?.dismiss()
        }
    }

    inner class RemoveDeviceCallback(private val unitId: Long) : FutureCallback<Boolean> {
        override fun onSuccess(result: Boolean?) {
            if(result == false) {
                devices.remove(unitId)
                progressSuppliers.remove(unitId)
                update()
            }
        }

        override fun onFailure(t: Throwable) {}
    }

    companion object {
        val EXECUTOR: Executor = Executors.newCachedThreadPool()

        const val TRANSFER_START = Int.MIN_VALUE
        const val TRANSFER_COMPLETE = Int.MAX_VALUE
    }

    data class GarminUsbDeviceState(val device: GarminUsbDevice, val isConnected: AtomicBoolean, val error: AtomicReference<String>, val progressProvider: AtomicReference<Consumer<Int?>>)
}