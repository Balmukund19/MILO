package com.milo.robot

import android.annotation.SuppressLint
import android.bluetooth.*
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.milo.core.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import java.util.ArrayDeque
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Direct BLE transport for Osmo Mobile 2. DJI Mobile SDK no longer supports this product. */
class OsmoMobile2GimbalController(private val context: Context): GimbalController {
    @Volatile override var state=GimbalState(); private set
    @Volatile var armed=false
    @Volatile private var requested=Drive()
    @Volatile private var commandMs=0L
    @Volatile private var telemetryMs=0L
    @Volatile private var lastWriteMs=0L
    @Volatile private var gatt:BluetoothGatt?=null
    @Volatile private var output:BluetoothGattCharacteristic?=null
    @Volatile private var gyroDegrees=0f
    @Volatile private var lastGyroDegrees=0f
    @Volatile private var testRunning=false
    @Volatile private var nextTestMs=0L
    @Volatile private var testDirection=1
    @Volatile private var writeMtu=23
    private val pendingWrites=ArrayDeque<ByteArray>()
    @Volatile private var writeInFlight=false
    private val guard=MotorGuard()
    private val main=Handler(Looper.getMainLooper())
    private val worker=Executors.newSingleThreadScheduledExecutor()
    private var active=true
    var onStatus:(String)->Unit={}
    var onDevices:(List<BluetoothDevice>)->Unit={}
    private fun status(s:String)=main.post { if(active) onStatus(s) }

    init { worker.scheduleAtFixedRate({ runCatching { tick() }.onFailure { armed=false; status("Motor transport error: ${it.javaClass.simpleName}") } },0,50,TimeUnit.MILLISECONDS) }

    @SuppressLint("MissingPermission") override fun connect() {
        val adapter=BluetoothAdapter.getDefaultAdapter()
        if(adapter==null || !adapter.isEnabled) { status("Turn on Bluetooth, then scan again."); return }
        val devices=adapter.bondedDevices.filter { it.name?.startsWith("Osmo",true)==true }
        onDevices(devices)
        when(devices.size) {
            0 -> status("No paired Osmo found. Pair the powered-on gimbal in Android Bluetooth settings first.")
            1 -> { status("Found paired Osmo. Connecting automatically…"); select(devices.single()) }
            else -> status("More than one paired Osmo found; remove extra pairings before testing.")
        }
    }

    @SuppressLint("MissingPermission") fun select(device:BluetoothDevice) {
        armed=false; stop(); disconnectGatt(); status("Connecting directly to ${device.name ?: "Osmo Mobile 2"}…")
        // OM2 exposes both a HID control link and a GATT control service.  On
        // newer Motorola firmware the platform must choose the transport.
        gatt=device.connectGatt(context,false,callback,BluetoothDevice.TRANSPORT_AUTO)
    }

    private val callback=object:BluetoothGattCallback() {
        override fun onConnectionStateChange(link:BluetoothGatt, code:Int, newState:Int) {
            if(code!=BluetoothGatt.GATT_SUCCESS || newState!=BluetoothProfile.STATE_CONNECTED) {
                armed=false; state=GimbalState(); status("Osmo Bluetooth connection failed (status $code). "); link.close(); return
            }
            gatt=link; writeMtu=23; status("Osmo linked. Negotiating a packet size for gimbal control…")
            if(!link.requestMtu(247)) {
                armed=false
                status("This phone could not negotiate the 21-byte Osmo control packet.")
                link.disconnect()
            }
        }
        override fun onMtuChanged(link:BluetoothGatt, mtu:Int, code:Int) {
            if(code!=BluetoothGatt.GATT_SUCCESS || mtu<23) {
                armed=false
                status("Osmo needs a BLE MTU of at least 23 bytes; negotiated $mtu (status $code).")
                link.disconnect(); return
            }
            writeMtu=mtu
            status("BLE packet size negotiated: $mtu bytes. Discovering control service…")
            link.discoverServices()
        }
        @SuppressLint("MissingPermission") override fun onServicesDiscovered(link:BluetoothGatt, code:Int) {
            val service=link.getService(SERVICE); val notify=service?.getCharacteristic(NOTIFY); val write=service?.getCharacteristic(WRITE)
            if(code!=BluetoothGatt.GATT_SUCCESS || notify==null || write==null) { armed=false; status("Osmo control service was not available."); return }
            output=write
            link.setCharacteristicNotification(notify,true)
            notify.getDescriptor(CCCD)?.let { descriptor -> link.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) }
            state=GimbalState(connected=true); telemetryMs=SystemClock.elapsedRealtime()
            status("Osmo Mobile 2 connected directly (BLE MTU $writeMtu). Motors remain disabled until enabled below.")
        }
        override fun onCharacteristicChanged(link:BluetoothGatt, characteristic:BluetoothGattCharacteristic, value:ByteArray) { telemetryMs=SystemClock.elapsedRealtime() }
        override fun onCharacteristicWrite(link:BluetoothGatt, characteristic:BluetoothGattCharacteristic, statusCode:Int) {
            if(statusCode!=BluetoothGatt.GATT_SUCCESS) {
                synchronized(pendingWrites) { pendingWrites.clear(); writeInFlight=false }
                status("Osmo rejected a command fragment (GATT $statusCode).")
            } else writeNextFragment()
        }
    }

    override fun drive(command:Drive) { requested=command.safe(.2f); commandMs=SystemClock.elapsedRealtime() }
    fun reportGyroMotion(degrees:Float) { gyroDegrees=degrees }
    fun startMovementLoop() {
        if(!state.connected) { status("Connect the Osmo before starting its movement loop."); return }
        armed=true; testRunning=true; testDirection=1; nextTestMs=0L; lastGyroDegrees=gyroDegrees
        status("Physical sweep test running: ±45° relative yaw, measuring phone gyro.")
    }
    fun stopMovementLoop() { testRunning=false }
    private fun tick() {
        val now=SystemClock.elapsedRealtime(); val current=state
        if(testRunning && current.connected && now>=nextTestMs) {
            val gyroChange=gyroDegrees-lastGyroDegrees
            if(nextTestMs>0L) status(if(gyroChange>=1f) "Gyro confirmed ${String.format("%.1f",gyroChange)}° of phone movement; continuing sweep."
                else "No phone gyro response yet; retrying the direct ±45° sweep.")
            lastGyroDegrees=gyroDegrees; sendRelative(testDirection*450,0); testDirection=-testDirection; nextTestMs=now+1500L
        }
        val command=guard.apply(requested,armed,current.connected,current.yaw,current.pitch,telemetryMs,commandMs,now,.05f)
        if(command!=Drive() || current.drive!=Drive()) send(command)
        state=state.copy(drive=command)
    }
    @SuppressLint("MissingPermission") private fun send(value:Drive) {
        if(writeMtu<24) return
        val now=SystemClock.elapsedRealtime()
        // Android serializes BLE writes. The OM2 accepts a steady 8 Hz control stream;
        // issuing no-response writes faster only reports the radio as busy.
        if(now-lastWriteMs<120L) return
        val characteristic=output ?: return
        // The direct OM2 protocol uses tenths of a degree per second.  The UI's
        // guarded 0.08 command should therefore be a visible 120°/s pulse,
        // rather than the imperceptible 4.8°/s produced by the old SDK scale.
        val yaw=(value.yaw*15000f).toInt().coerceIn(-1200,1200); val pitch=(value.pitch*15000f).toInt().coerceIn(-1200,1200)
        val type=writeType(characteristic)
        if(writePacket(characteristic, rotatePacket(yaw,pitch,0x80), type)) lastWriteMs=now
    }
    @SuppressLint("MissingPermission") private fun sendRelative(yaw:Int,pitch:Int) {
        if(writeMtu<23) { status("Waiting for a usable BLE packet size before sending the gimbal command."); return }
        val characteristic=output ?: return
        val type=writeType(characteristic)
        if(writePacket(characteristic, rotatePacket(yaw,pitch,0x04), type)) lastWriteMs=SystemClock.elapsedRealtime()
    }
    @SuppressLint("MissingPermission") private fun writePacket(characteristic:BluetoothGattCharacteristic, packet:ByteArray, type:Int):Boolean {
        // OM2 commands are 21 bytes. Its active BLE link advertises MTU 23,
        // leaving 20 bytes per ATT write; send the checksum byte as fragment 2.
        val chunk=(writeMtu-3).coerceAtLeast(1)
        synchronized(pendingWrites) {
            var offset=0
            while(offset<packet.size) {
            val end=minOf(packet.size,offset+chunk)
                pendingWrites.addLast(packet.copyOfRange(offset,end))
            offset=end
            }
            if(writeInFlight) return true
            writeInFlight=true
        }
        return writeNextFragment()
    }
    private fun writeType(characteristic:BluetoothGattCharacteristic)=if(characteristic.properties and BluetoothGattCharacteristic.PROPERTY_WRITE != 0) BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT else BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
    @SuppressLint("MissingPermission") private fun writeNextFragment():Boolean {
        val next=synchronized(pendingWrites) {
            if(pendingWrites.isEmpty()) { writeInFlight=false; return true }
            pendingWrites.removeFirst()
        }
        val characteristic=output ?: return false
        val result=gatt?.writeCharacteristic(characteristic,next,writeType(characteristic))
        if(result!=BluetoothGatt.GATT_SUCCESS) {
            synchronized(pendingWrites) { pendingWrites.clear(); writeInFlight=false }
            status("Android could not queue the next Osmo command fragment.")
            return false
        }
        return true
    }
    private fun rotatePacket(yaw:Int,pitch:Int,mode:Int):ByteArray {
        // DJI uses a different command selector for a timed relative move than
        // for continuous speed control.  The physical test loop uses mode 0x04.
        val selector=if(mode==0x80) 0x0c else 0x14
        val body=byteArrayOf(0x02,0x04,0x01,0x00,0x00,0x04,selector.toByte())
        val payload=ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putShort(yaw.toShort()).putShort(0).putShort(pitch.toShort()).put(mode.toByte()).put(10).array()
        val crc=crc16(body+payload)
        return byteArrayOf(0x55,0x15,0x04,0xa9.toByte())+body+payload+byteArrayOf(crc.toByte(),(crc shr 8).toByte())
    }
    private fun crc16(data:ByteArray):Int {
        var crc=0xdf0c
        data.forEach { byte ->
            crc=crc xor (byte.toInt() and 0xff)
            repeat(8) { crc=if((crc and 1)!=0) (crc shr 1) xor 0x8408 else crc shr 1 }
        }
        return crc and 0xffff
    }
    override fun stop() { requested=Drive(); commandMs=0; worker.execute { guard.reset(); send(Drive()); state=state.copy(drive=Drive()) } }
    override fun center() { drive(Drive((-state.yaw*.025f).coerceIn(-.1f,.1f),(-state.pitch*.025f).coerceIn(-.1f,.1f))) }
    override fun disconnect() { testRunning=false; armed=false; stop(); disconnectGatt(); state=GimbalState() }
    @SuppressLint("MissingPermission") private fun disconnectGatt() { output=null; gatt?.disconnect(); gatt?.close(); gatt=null }
    fun close() { disconnect(); active=false; worker.shutdown() }
    companion object {
        private val SERVICE=UUID.fromString("0000fff0-0000-1000-8000-00805f9b34fb")
        private val NOTIFY=UUID.fromString("0000fff4-0000-1000-8000-00805f9b34fb")
        private val WRITE=UUID.fromString("0000fff5-0000-1000-8000-00805f9b34fb")
        private val CCCD=UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }
}
