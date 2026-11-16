package com.milo.robot
import android.app.Activity
import com.milo.core.GimbalController
import com.milo.core.SimulatedGimbalController
object HardwareEntry {
    const val available = false
    const val subtitle = "Motion lab · simulator mode"
    const val connectingText = "Simulator connected"
    const val gimbalKind = "simulation"
    fun createGimbal(activity: Activity): GimbalController = SimulatedGimbalController()
    fun setMotorControl(gimbal: GimbalController, enabled: Boolean) = Unit
    fun reportAngles(gimbal:GimbalController,yaw:Float,pitch:Float,pitchLimit:Float,yawLimit:Float=67.5f) = Unit
    fun setFastTravel(gimbal:GimbalController,enabled:Boolean) = Unit
}
