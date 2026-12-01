package io.coderf.arklab.media.helper

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import io.coderf.arklab.media.utils.ExifUtil

/**
 * 拍照瞬间采集设备姿态与位置（尽力而为，无权限或无传感器时不填充对应字段）。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/1
 */
class CaptureMetadataHelper(context: Context?) {

    private val appContext: Context? = context?.applicationContext
    private val orientationHelper: DeviceOrientationHelper = DeviceOrientationHelper(appContext)

    fun start() {
        orientationHelper.start()
    }

    fun stop() {
        orientationHelper.stop()
    }

    /**
     * 在系统相机写完图片后调用，采集当前快照。
     */
    fun snapshot(): ExifUtil.CaptureMetadata {
        val metadata = ExifUtil.CaptureMetadata()
        val orientation = orientationHelper.getCurrentOrientation()
        if (orientation != null) {
            metadata.pitch = orientation.pitch
            metadata.yaw = orientation.yaw
            metadata.roll = orientation.roll
            metadata.hasOrientation = true
        }
        val location = getLastKnownLocation()
        if (location != null) {
            metadata.latitude = location.latitude
            metadata.longitude = location.longitude
            if (location.hasAltitude()) {
                metadata.height = location.altitude
            }
            metadata.hasLocation = true
        }
        return metadata
    }

    private fun getLastKnownLocation(): Location? {
        val context = appContext ?: return null
        if (!hasLocationPermission(context)) {
            return null
        }
        try {
            val locationManager =
                context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                    ?: return null
            var best: Location? = null
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                best = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            }
            if (best == null && locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                best = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            }
            if (best == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                best = locationManager.getLastKnownLocation(LocationManager.FUSED_PROVIDER)
            }
            return best
        } catch (_: SecurityException) {
            return null
        }
    }

    private fun hasLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    }
}