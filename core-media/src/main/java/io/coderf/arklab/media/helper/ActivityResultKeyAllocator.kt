package io.coderf.arklab.media.helper

import android.os.Bundle
import androidx.lifecycle.LifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryOwner
import java.util.concurrent.atomic.AtomicInteger

/**
 * 为同一 [LifecycleOwner] 上多个 [MediaLifecycleObserver] 分配稳定的
 * Activity Result registry key 前缀，便于配置变更 / 进程恢复后按相同顺序复用 key。
 *
 * 自定义前缀请走 [io.coderf.arklab.media.MediaBuilder.setActivityResultKeyPrefix]。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/1 16:50
 */
internal object ActivityResultKeyAllocator {

    private const val STATE_PROVIDER_KEY = "arklab.media.activity_result_key_alloc"
    private const val STATE_NEXT_INDEX = "next_index"

    private val lock = Any()
    private val ownerState = mutableMapOf<LifecycleOwner, OwnerAllocState>()

    fun obtainNamespace(owner: LifecycleOwner, customPrefix: String?): String {
        val trimmed = customPrefix?.trim()
        if (!trimmed.isNullOrEmpty()) {
            return trimmed
        }
        val base = "arklab.media.${owner.javaClass.name}"
        val savedOwner = owner as? SavedStateRegistryOwner
            ?: return "$base#${System.identityHashCode(owner)}"

        synchronized(lock) {
            val state = ownerState.getOrPut(owner) {
                createOwnerState(owner, savedOwner.savedStateRegistry)
            }
            val index = state.nextIndex.getAndIncrement()
            return "$base#$index"
        }
    }

    private fun createOwnerState(
        owner: LifecycleOwner,
        registry: SavedStateRegistry,
    ): OwnerAllocState {
        val restored = try {
            registry.consumeRestoredStateForKey(STATE_PROVIDER_KEY)
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: IllegalStateException) {
            null
        }
        val start = restored?.getInt(STATE_NEXT_INDEX, 0) ?: 0
        val state = OwnerAllocState(AtomicInteger(start))
        try {
            registry.registerSavedStateProvider(STATE_PROVIDER_KEY) {
                Bundle().apply {
                    putInt(STATE_NEXT_INDEX, state.nextIndex.get())
                }
            }
        } catch (_: IllegalArgumentException) {
            // 已注册则忽略（同一 owner 重复创建分配器）
        }
        owner.lifecycle.addObserver(object : androidx.lifecycle.DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                synchronized(lock) {
                    ownerState.remove(owner)
                }
            }
        })
        return state
    }

    private class OwnerAllocState(
        val nextIndex: AtomicInteger,
    )
}
