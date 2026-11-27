package com.nexalarm.app.viewmodel

import android.app.Application
import android.content.Context
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import com.nexalarm.app.service.TimeActivityContract
import com.nexalarm.app.service.TimerLiveActivityService

class TimerViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("timer_state", Context.MODE_PRIVATE)

    // 從持久化狀態還原（若上次正在執行，則計算經過時間）
    private val _totalSeconds = MutableStateFlow(prefs.getInt("totalSec", 300))
    val totalSeconds: StateFlow<Int> = _totalSeconds

    private val _remainingSeconds = MutableStateFlow(run {
        val savedRemaining = prefs.getInt("remainingSec", 300)
        val startedAt = prefs.getLong("startedAt", 0L)
        val wasRunning = prefs.getBoolean("isRunning", false)
        if (wasRunning && startedAt > 0L) {
            val elapsed = ((System.currentTimeMillis() - startedAt) / 1000).toInt()
            (savedRemaining - elapsed).coerceAtLeast(0)
        } else {
            savedRemaining
        }
    })
    val remainingSeconds: StateFlow<Int> = _remainingSeconds

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning

    private val _isFinished = MutableStateFlow(false)
    val isFinished: StateFlow<Boolean> = _isFinished

    private var tickJob: Job? = null

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.getStringExtra(TimeActivityContract.EXTRA_KIND) == TimeActivityContract.KIND_TIMER) {
                reloadFromPreferences()
            }
        }
    }

    init {
        ContextCompat.registerReceiver(
            application,
            stateReceiver,
            IntentFilter(TimeActivityContract.ACTION_STATE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        val wasRunning = prefs.getBoolean("isRunning", false)
        if (wasRunning && _remainingSeconds.value > 0) {
            startTicking()
        } else if (_remainingSeconds.value <= 0 && wasRunning) {
            _isFinished.value = true
            prefs.edit().putBoolean("isRunning", false).apply()
        }
    }

    private fun reloadFromPreferences() {
        tickJob?.cancel()
        val saved = prefs.getInt("remainingSec", prefs.getInt("totalSec", 300))
        val running = prefs.getBoolean("isRunning", false)
        val startedAt = prefs.getLong("startedAt", 0L)
        _totalSeconds.value = prefs.getInt("totalSec", 300)
        _remainingSeconds.value = if (running && startedAt > 0L) {
            (saved - ((System.currentTimeMillis() - startedAt) / 1000L).toInt()).coerceAtLeast(0)
        } else saved
        _isFinished.value = prefs.getBoolean("isFinished", false)
        _isRunning.value = running && _remainingSeconds.value > 0
        if (_isRunning.value) startTicking()
    }

    fun setDuration(seconds: Int) {
        tickJob?.cancel()
        _isRunning.value = false
        _isFinished.value = false
        _totalSeconds.value = seconds
        _remainingSeconds.value = seconds
        prefs.edit()
            .putInt("totalSec", seconds)
            .putInt("remainingSec", seconds)
            .putBoolean("isRunning", false)
            .putBoolean("isFinished", false)
            .putLong("startedAt", 0L)
            .apply()
    }

    fun toggle() {
        if (_isRunning.value) pause() else start()
    }

    private fun start() {
        if (_remainingSeconds.value <= 0) return
        _isFinished.value = false
        prefs.edit()
            .putBoolean("isRunning", true)
            .putInt("remainingSec", _remainingSeconds.value)
            .putLong("startedAt", System.currentTimeMillis())
            .apply()
        startTicking()
        TimerLiveActivityService.sync(getApplication())
    }

    private fun startTicking() {
        _isRunning.value = true
        tickJob = viewModelScope.launch {
            while (_isRunning.value && _remainingSeconds.value > 0) {
                delay(1000)
                if (_isRunning.value) {
                    _remainingSeconds.value = _remainingSeconds.value - 1
                    if (_remainingSeconds.value <= 0) {
                        _isRunning.value = false
                        _isFinished.value = true
                        prefs.edit().putBoolean("isRunning", false).putInt("remainingSec", 0).apply()
                    }
                }
            }
        }
    }

    private fun pause() {
        _isRunning.value = false
        tickJob?.cancel()
        prefs.edit()
            .putBoolean("isRunning", false)
            .putInt("remainingSec", _remainingSeconds.value)
            .putLong("startedAt", 0L)
            .apply()
        TimerLiveActivityService.sync(getApplication())
    }

    fun reset() {
        _isRunning.value = false
        _isFinished.value = false
        tickJob?.cancel()
        _remainingSeconds.value = _totalSeconds.value
        prefs.edit()
            .putBoolean("isRunning", false)
            .putInt("remainingSec", _totalSeconds.value)
            .putLong("startedAt", 0L)
            .apply()
        getApplication<Application>().startService(
            Intent(getApplication(), TimerLiveActivityService::class.java)
                .setAction(TimerLiveActivityService.ACTION_RESET),
        )
    }

    fun addOneMinute() {
        _totalSeconds.value += 60
        _remainingSeconds.value += 60
        if (_isRunning.value) {
            // 更新 startedAt 使下次重啟時計算正確
            prefs.edit()
                .putInt("remainingSec", _remainingSeconds.value)
                .putLong("startedAt", System.currentTimeMillis())
                .apply()
        } else {
            prefs.edit()
                .putInt("totalSec", _totalSeconds.value)
                .putInt("remainingSec", _remainingSeconds.value)
                .apply()
        }
        TimerLiveActivityService.sync(getApplication())
    }

    override fun onCleared() {
        getApplication<Application>().unregisterReceiver(stateReceiver)
        super.onCleared()
    }
}
