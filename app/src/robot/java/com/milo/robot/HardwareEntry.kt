package com.milo.robot
import android.app.Activity
import com.milo.core.GimbalController
object HardwareEntry {
    const val available = true
    const val subtitle = "Physical Osmo Mobile 2 · Milo hardware mode"
    const val connectingText = "Connecting directly to the paired Osmo Mobile 2…"
    const val gimbalKind = "physical Osmo"
    fun createGimbal(activity: Activity): GimbalController = OsmoMobile2GimbalController(activity)
    fun setMotorControl(gimbal: GimbalController, enabled: Boolean) {
        (gimbal as? OsmoMobile2GimbalController)?.armed=enabled
    }
    fun reportAngles(gimbal:GimbalController,yaw:Float,pitch:Float,pitchLimit:Float,yawLimit:Float=67.5f) {
        (gimbal as? OsmoMobile2GimbalController)?.reportAngles(yaw,pitch,pitchLimit,yawLimit)
    }
    fun setFastTravel(gimbal:GimbalController,enabled:Boolean){(gimbal as? OsmoMobile2GimbalController)?.fastTravel=enabled}
}
