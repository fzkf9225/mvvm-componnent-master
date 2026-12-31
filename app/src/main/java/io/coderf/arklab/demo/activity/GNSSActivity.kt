package io.coderf.arklab.demo.activity

import android.location.Location
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity
import io.coderf.arklab.core.utils.DateUtil
import io.coderf.arklab.demo.api.GpsDemoSettingHelper
import io.coderf.arklab.demo.bean.UseCase
import io.coderf.arklab.demo.databinding.ActivityGnssBinding
import io.coderf.arklab.demo.impl.GnssSessionDelegateImpl
import io.coderf.arklab.demo.viewmodel.GNSSViewModel
import io.coderf.arklab.gnss.api.GnssSessionEvent
import io.coderf.arklab.gnss.api.GpsStarter
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * GpsStarter 多案例 Demo：权限 / 单次 / 持续 / Flow / 暂停恢复，参数经 [GpsDemoSettingHelper] 持久化。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/1 10:50
 */
@AndroidEntryPoint
class GNSSActivity : BaseVbActivity<GNSSViewModel, ActivityGnssBinding>() {

    private var useCase: UseCase? = null
    private lateinit var gpsStarter: GpsStarter
    private var flowJob: Job? = null
    private val gnssSessionDelegate by lazy { GnssSessionDelegateImpl(this) }

    private enum class GpsCase {
        Permission,
        Single,
        Continuous,
        FlowContinuous,
        FlowOnce,
        Pause,
        Resume,
        Stop
    }

    override fun setTitleBar(): String = "GPS 工具类"

    override fun initView(savedInstanceState: Bundle?) {
        gpsStarter = GpsStarter(lifecycleOwner = this, context = this,stopServiceOnDestroy = true)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                gpsStarter.sessionState.collect { state ->
                    state.pendingEvents.forEach { event ->
                        when (event) {
                            is GnssSessionEvent.PermissionOrGpsFailed ->
                                showStatus("权限/GPS失败：${event.message}")
                            is GnssSessionEvent.LimitTracking ->
                                showStatus("已达最大记录时长：${event.maxMinutes} 分钟")
                            is GnssSessionEvent.OnceFailed ->
                                showStatus("单次定位失败：${event.reason}")
                        }
                        gpsStarter.consumeEvent(event.id)
                    }
                }
            }
        }
        bindSettingsToUi()
        refreshSummary()
        bindCases()
        binding.btnSaveSettings.setOnClickListener { saveSettingsFromUi() }
        binding.btnResetSettings.setOnClickListener {
            GpsDemoSettingHelper.resetToDefaults()
            bindSettingsToUi()
            gnssSessionDelegate.reloadFromSettings()
            refreshSummary("已恢复默认配置")
        }
    }

    override fun initData(bundle: Bundle?) {
        useCase = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            bundle?.getParcelable("args", UseCase::class.java)
        } else {
            @Suppress("DEPRECATION")
            bundle?.getParcelable("args")
        }
        toolbarBind?.toolbarConfig?.setTitle(useCase?.name)
    }

    private fun bindCases() {
        binding.btnCasePermission.setOnClickListener { runCase(GpsCase.Permission) }
        binding.btnCaseSingle.setOnClickListener { runCase(GpsCase.Single) }
        binding.btnCaseContinuous.setOnClickListener { runCase(GpsCase.Continuous) }
        binding.btnCaseFlow.setOnClickListener { runCase(GpsCase.FlowContinuous) }
        binding.btnCaseFlowOnce.setOnClickListener { runCase(GpsCase.FlowOnce) }
        binding.btnCasePause.setOnClickListener { runCase(GpsCase.Pause) }
        binding.btnCaseResume.setOnClickListener { runCase(GpsCase.Resume) }
        binding.btnCaseStop.setOnClickListener { runCase(GpsCase.Stop) }
    }

    private fun runCase(case: GpsCase) {
        when (case) {
            GpsCase.Permission -> gpsStarter.checkPermissionsOnly { ok, message ->
                showStatus("权限检测：$ok\n$message")
            }

            GpsCase.Single -> {
                prepareStart()
                showStatus("单次定位中…")
                flowJob = gpsStarter.requestOnce(gnssSessionDelegate) { location ->
                    showStatus("【单次定位】\n${formatLocation(location)}")
                }
            }

            GpsCase.Continuous -> {
                prepareStart()
                showStatus("持续定位中…")
                flowJob = gpsStarter.startLocationFlow(
                    sessionDelegate = gnssSessionDelegate,
                    onLocation = { location ->
                        showStatus("【持续】\n${formatLocation(location)}")
                    }
                )
            }

            GpsCase.FlowContinuous -> {
                prepareStart()
                showStatus("Flow 持续定位中…")
                gpsStarter.start(sessionDelegate = gnssSessionDelegate, once = false)
                flowJob = lifecycleScope.launch {
                    gpsStarter.locations.collect { location ->
                        showStatus("【Flow 持续】\n${formatLocation(location)}")
                    }
                }
            }

            GpsCase.FlowOnce -> {
                prepareStart()
                showStatus("Flow 单次定位中…")
                flowJob = gpsStarter.requestOnce(gnssSessionDelegate) { location ->
                    showStatus("【Flow 单次】\n${formatLocation(location)}")
                }
            }

            GpsCase.Pause -> {
                gpsStarter.pause()
                showStatus("已暂停点位分发（硬件可继续跑）\npaused=${gpsStarter.isPaused()}")
            }

            GpsCase.Resume -> {
                gpsStarter.resume()
                showStatus("已恢复点位分发\npaused=${gpsStarter.isPaused()}")
            }

            GpsCase.Stop -> {
                stopAllLocation()
                showStatus("全部定位已停止")
            }
        }
    }

    private fun prepareStart() {
        // 启动前把当前表单落盘并刷新 Callback，保证本次会话用最新参数
        if (!persistSettingsSilent()) {
            showToast("有参数格式错误，已用上次有效配置启动")
        }
        stopAllLocation()
        gnssSessionDelegate.reloadFromSettings()
        refreshSummary()
    }

    private fun stopAllLocation() {
        flowJob?.cancel()
        flowJob = null
        gpsStarter.stop()
    }

    private fun bindSettingsToUi() {
        val s = GpsDemoSettingHelper
        binding.switchHighPower.isChecked = s.getHighPowerModeEnabled()
        binding.switchPassive.isChecked = s.getEnablePassive()
        binding.switchFileLog.isChecked = s.getFileLogEnabled()
        binding.switchFilterJump.isChecked = s.getFilterLargeJump()
        binding.switchFilterStale.isChecked = s.getFilterStaleLocation()
        binding.switchStationary.isChecked = s.getEnableStationaryJitterFilter()
        binding.switchPreferGps.isChecked = s.getPreferGpsOverNetwork()
        binding.switchFilterReplay.isChecked = s.getFilterLocationReplay()
        binding.etHighPowerInterval.setText(s.getHighPowerIntervalMs().toString())
        binding.etMinTime.setText(s.getMinTimeInterval().toString())
        binding.etMinDistance.setText(s.getMinDistanceInterval().toString())
        binding.etMinAccuracy.setText(s.getMinAccuracy().toString())
        binding.etMaxDuration.setText(s.getMaxTrackDurationMinutes().toString())
        binding.etFilePrefix.setText(s.getFileNamePrefix())
        binding.etStationaryDuration.setText(s.getStationaryMinDurationSeconds().toString())
        binding.etStationaryRadius.setText(s.getStationaryRadiusMeters().toString())
        binding.etStationaryMove.setText(s.getStationaryMinMoveMeters().toString())
        binding.etGpsHoldSeconds.setText(s.getGpsPreferenceHoldSeconds().toString())
        binding.etGpsAcquireTimeout.setText(s.getGpsAcquireTimeoutSeconds().toString())
    }

    private fun saveSettingsFromUi() {
        if (!persistSettingsSilent()) {
            Toast.makeText(this, "请检查数字格式", Toast.LENGTH_SHORT).show()
            return
        }
        gnssSessionDelegate.reloadFromSettings()
        refreshSummary("配置已保存")
        Toast.makeText(this, "已保存到 MMKV", Toast.LENGTH_SHORT).show()
    }

    private fun formText(value: CharSequence?): String = value?.toString()?.trim().orEmpty()

    private fun persistSettingsSilent(): Boolean {
        return try {
            val s = GpsDemoSettingHelper
            s.setHighPowerModeEnabled(binding.switchHighPower.isChecked)
            s.setEnablePassive(binding.switchPassive.isChecked)
            s.setFileLogEnabled(binding.switchFileLog.isChecked)
            s.setFilterLargeJump(binding.switchFilterJump.isChecked)
            s.setFilterStaleLocation(binding.switchFilterStale.isChecked)
            s.setEnableStationaryJitterFilter(binding.switchStationary.isChecked)
            s.setPreferGpsOverNetwork(binding.switchPreferGps.isChecked)
            s.setFilterLocationReplay(binding.switchFilterReplay.isChecked)
            s.setHighPowerIntervalMs(formText(binding.etHighPowerInterval.text).toLong())
            s.setMinTimeInterval(formText(binding.etMinTime.text).toLong())
            s.setMinDistanceInterval(formText(binding.etMinDistance.text).toFloat())
            s.setMinAccuracy(formText(binding.etMinAccuracy.text).toFloat())
            s.setMaxTrackDurationMinutes(formText(binding.etMaxDuration.text).toLong())
            s.setFileNamePrefix(formText(binding.etFilePrefix.text))
            s.setStationaryMinDurationSeconds(formText(binding.etStationaryDuration.text).toInt())
            s.setStationaryRadiusMeters(formText(binding.etStationaryRadius.text).toFloat())
            s.setStationaryMinMoveMeters(formText(binding.etStationaryMove.text).toFloat())
            s.setGpsPreferenceHoldSeconds(formText(binding.etGpsHoldSeconds.text).toInt())
            s.setGpsAcquireTimeoutSeconds(formText(binding.etGpsAcquireTimeout.text).toInt())
            true
        } catch (_: NumberFormatException) {
            false
        }
    }

    private fun refreshSummary(extra: String? = null) {
        binding.tvConfigSummary.text = GpsDemoSettingHelper.summary()
        if (extra != null) {
            showStatus(extra)
        }
    }

    private fun showStatus(text: String) {
        binding.tvMessage.text = text
    }

    private fun formatLocation(location: Location?): String {
        if (location == null) return "定位失败，请检查 GPS 与权限"
        val receiveAt = System.currentTimeMillis()
        return buildString {
            // 接收墙钟：高功耗主动拉取常反复拿到同一缓存点，loc.time 不变，不能只看定位时间
            appendLine("接收: ${DateUtil.longToString(receiveAt, DateUtil.DEFAULT_DATE_TIME_FORMAT)}")
            appendLine("定位: ${DateUtil.longToString(location.time, DateUtil.DEFAULT_DATE_TIME_FORMAT)}")
            appendLine("来源: ${location.provider ?: "unknown"}")
            appendLine("纬度: ${location.latitude}")
            appendLine("经度: ${location.longitude}")
            appendLine("海拔: ${location.altitude} m")
            appendLine("精度: ${location.accuracy} m")
            appendLine("垂直精度: ${location.verticalAccuracyMeters} m")
            appendLine("速度: ${location.speed} m/s")
            append("方位: ${location.bearing}°")
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            gpsStarter.sessionState.collect {
                it.lastAccuracyMeters
            }
        }
    }

    override fun onPause() {
        // 离开页面前静默落盘，避免只改开关/输入却未点「保存」导致重进丢失
        persistSettingsSilent()
        super.onPause()
    }

    override fun onDestroy() {
        // 默认销毁页不停服；GpsStarter 会随 lifecycleOwner 自动 detach。需要停服请点「停止」或通知 STOP。
        flowJob?.cancel()
        flowJob = null
        super.onDestroy()
    }

    companion object {
        const val STOP_ACTION_REQUEST_CODE = 110
    }
}
