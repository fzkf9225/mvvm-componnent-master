package io.coderf.arklab.scan

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import androidx.activity.ComponentActivity
import io.coderf.arklab.common.api.CapabilityRegistry
import io.coderf.arklab.common.inter.QrScanBridgeLauncher
import io.coderf.arklab.scan.scan.QrScanConfig
import io.coderf.arklab.scan.scan.QrScanHelper

/**
 * 扫码模块自动注册 Bridge 启动器。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 11:20
 */
class ScanInitProvider : ContentProvider() {

    override fun onCreate(): Boolean {
        CapabilityRegistry.setQrScanBridgeLauncher(object : QrScanBridgeLauncher {
            override fun create(activity: ComponentActivity): QrScanBridgeLauncher.Session {
                return object : QrScanBridgeLauncher.Session {
                    private var pending: QrScanBridgeLauncher.Callback? = null
                    private val helper = QrScanHelper(activity, object : QrScanHelper.Callback {
                        override fun onSuccess(content: String) {
                            pending?.onSuccess(content)
                            pending = null
                        }

                        override fun onCancel() {
                            pending?.onCancel()
                            pending = null
                        }

                        override fun onError(message: String) {
                            pending?.onError(message)
                            pending = null
                        }
                    })

                    override fun launch(callback: QrScanBridgeLauncher.Callback) {
                        pending = callback
                        helper.launch(QrScanConfig.defaults().setHandleResultInPage(false))
                    }
                }
            }
        })
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}
