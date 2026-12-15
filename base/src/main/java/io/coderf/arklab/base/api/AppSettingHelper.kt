package io.coderf.arklab.base.api

import io.coderf.arklab.common.api.MMKVHelper

/**
 * app配置设置
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/3/3 10:07
 */
class AppSettingHelper {
    companion object {
        /**
         * 默认文件夹名称
         */
        public const val FOLDER_NAME = "uacs"

        /**
         * 是否有新版本app
         */
        public var hasNewVersion = false

        /**
         * wifi自动下载
         */
        private const val WIFI_AUTO_DOWNLOAD: String = "WIFI_AUTO_DOWNLOAD"

        /**
         * wifi自动下载
         *
         * @param isAuto true自动下载 false不自动下载
         */
        fun setWifiAuto(isAuto: Boolean?) {
            MMKVHelper.getInstance().put(WIFI_AUTO_DOWNLOAD, isAuto)
        }

        /**
         * wifi自动下载
         */
        fun getWifiAuto(): Boolean {
            return MMKVHelper.getInstance().getBoolean(WIFI_AUTO_DOWNLOAD, false)
        }


    }

}