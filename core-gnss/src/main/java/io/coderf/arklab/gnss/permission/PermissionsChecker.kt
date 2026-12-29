package io.coderf.arklab.gnss.permission

import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

/**
 * 检查权限的工具类
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/29 11:13
 */
class PermissionsChecker private constructor() {

    /**
     * 判断权限集合
     */
    fun lacksPermissions(mContext: Context, vararg permissions: String): Boolean {
        for (permission in permissions) {
            if (lacksPermission(mContext, permission)) {
                return true
            }
        }
        return false
    }

    /**
     * 判断权限集合
     */
    fun lacksPermissions(mContext: Context, permissions: List<String>): Boolean {
        for (permission in permissions) {
            if (lacksPermission(mContext, permission)) {
                return true
            }
        }
        return false
    }

    /**
     * 判断是否缺少权限
     */
    private fun lacksPermission(mContext: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(mContext, permission) ==
            PackageManager.PERMISSION_DENIED
    }

    private object PermissionsCheckerHolder {
        val INSTANCE = PermissionsChecker()
    }

    companion object {
        @JvmStatic
        fun getInstance(): PermissionsChecker = PermissionsCheckerHolder.INSTANCE
    }
}