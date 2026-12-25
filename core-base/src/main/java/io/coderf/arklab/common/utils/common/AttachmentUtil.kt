package io.coderf.arklab.common.utils.common

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.text.TextUtils
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.core.content.FileProvider
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import io.coderf.arklab.common.api.AppManager
import io.coderf.arklab.common.api.CapabilityRegistry.previewLauncher
import io.coderf.arklab.common.api.CapabilityRegistry.toastPreviewMissing
import io.coderf.arklab.common.api.CapabilityRegistry.toastVideoMissing
import io.coderf.arklab.common.api.CapabilityRegistry.videoLauncher
import io.coderf.arklab.common.api.Config
import io.coderf.arklab.common.api.ConstantsHelper
import io.coderf.arklab.common.bean.AttachmentBean
import io.coderf.arklab.common.bean.PopupWindowBean
import io.coderf.arklab.common.enums.AttachmentTypeEnum
import io.coderf.arklab.common.listener.OnOptionBottomMenuClickListener
import io.coderf.arklab.common.utils.download.DownloadClient
import io.coderf.arklab.common.utils.download.core.config.DownloadConfig
import io.coderf.arklab.common.utils.log.LogUtil
import io.coderf.arklab.common.widget.dialog.MenuDialog
import io.coderf.arklab.core.utils.CollectionUtil
import io.coderf.arklab.core.utils.CoreExecutors.io
import io.coderf.arklab.core.utils.CoreExecutors.main
import io.coderf.arklab.core.utils.FileUtil.getFileName
import io.coderf.arklab.core.utils.FileUtil.getFileNameByUrl
import io.coderf.arklab.core.utils.FileUtil.getUrlFileExtensionName
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.util.ArrayList
import androidx.core.net.toUri
import io.coderf.arklab.core.utils.ext.isNotNullOrBlank

/**
 * AttachmentUtil 类。
 * 
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2024/2/28 10:53
 */
object AttachmentUtil {
    const val TAG: String = "AttachmentUtil"

    @JvmStatic
    fun toStringList(attachmentList: MutableList<AttachmentBean?>?): MutableList<String?>? {
        if (attachmentList == null) {
            return null
        }
        return attachmentList.map { it?.path }.toMutableList()
    }

    /**
     * 列表/宫格等小图展示地址。preferThumbnail 为 true 且缩略图非空时优先 thumbnailPath，否则回退 path。
     * 
     * @param attachment      附件，可为空
     * @param preferThumbnail 是否优先缩略图
     * @return 展示地址；attachment 为空时返回空串
     */
    @JvmStatic
    fun getDisplayPath(attachment: AttachmentBean?, preferThumbnail: Boolean): String? {
        if (attachment == null) {
            return ""
        }
        return attachment.getDisplayPath(preferThumbnail)
    }


    @JvmStatic
    fun toUriList(attachmentList: MutableList<AttachmentBean>?): MutableList<Uri>? {
        if (attachmentList == null) {
            return null
        }

        return attachmentList.map { Uri.parse(it.path) }.toMutableList()
    }

    @JvmStatic
    fun toUriStringList(attachmentList: MutableList<AttachmentBean>?): MutableList<String>? {
        if (attachmentList == null) {
            return null
        }
        return attachmentList.map { it.path }.toMutableList()
    }

    @JvmStatic
    fun uriListToUriStringList(uriList: MutableList<Uri>?): MutableList<String>? {
        if (uriList == null) {
            return null
        }
        return uriList.map { it.toString() }.toMutableList()
    }

    @JvmStatic
    fun uriStringListToUriList(uriStringList: MutableList<String>?): MutableList<Uri>? {
        if (uriStringList == null) {
            return null
        }
        return uriStringList.map { it.toUri() }.toMutableList()
    }

    /**
     * 本地文件绝对地址转 List&lt;AttachmentBean&gt;
     * 
     * @param stringList 本地绝对地址集合
     */
    @JvmStatic
    fun toAttachmentList(stringList: MutableList<String>?): MutableList<AttachmentBean>? {
        if (stringList == null) {
            return null
        }
        val appContext: Context? = Config.getInstance().application
        return stringList.map { str ->
            val attachment = AttachmentBean()
            attachment.path = str
            attachment.fileName = getFileName(str)
            if (!TextUtils.isEmpty(str)) {
                val file = File(str)
                if (file.isFile()) {
                    attachment.fileSize = file.length().toString()
                }
                val mediaType = getMediaType(appContext, null, str)
                if (mediaType != null) {
                    attachment.fileType = mediaType.typeValue
                }
            }
            attachment
        }.toMutableList()
    }

    @SuppressLint("Range")
    @JvmStatic
    fun uriListToAttachmentList(uriList: MutableList<Uri>?): MutableList<AttachmentBean>? {
        return uriListToAttachmentList(Config.getInstance().application, uriList)
    }

    /**
     * 后台解析实况 / Motion Photo 并写入 [AttachmentBean.setLiveInfo]，
     * 供列表角标与预览识别。完成后在主线程回调（若有写入）。
     * 
     * @param context  Context
     * @param list     附件列表（会原地改 liveInfo）
     * @param onEnriched 主线程回调；无任何写入时不回调
     */
    @JvmStatic
    fun enrichLiveInfoAsync(
        context: Context?,
        list: MutableList<AttachmentBean>?,
        onEnriched: Runnable?
    ) {
        if (context == null || CollectionUtil.isEmpty(list)) {
            return
        }
        val app = context.applicationContext
        io().execute(Runnable {
            var changed = false
            for (bean in list!!) {
                try {
                    if (MotionPhotoResolver.enrichAttachment(app, bean)) {
                        changed = true
                    }
                } catch (e: Exception) {
                    LogUtil.loggerE("AttachmentUtil", "enrichLiveInfoAsync: $e")
                }
            }
            if (changed && onEnriched != null) {
                main().execute(onEnriched)
            }
        })
    }

    @SuppressLint("Range")
    @JvmStatic
    fun uriListToAttachmentList(
        context: Context?,
        uriList: MutableList<Uri>?
    ): MutableList<AttachmentBean>? {
        if (uriList == null) {
            return null
        }
        if (context == null) {
            return null
        }
        val contentResolver = context.contentResolver ?: return null

        return uriList.map { uri ->
            val attachment = AttachmentBean()
            attachment.path = uri.toString()
            try {
                attachment.fileType = getAttachmentTypeByUri(
                    context,
                    uri
                ).typeValue
            } catch (e: Exception) {
                e.printStackTrace()
            }
            try {
                contentResolver.query(
                    uri,
                    arrayOf<String>(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null, null, null
                ).use { cursor ->
                    if (cursor != null && cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                            attachment.fileName = cursor.getString(nameIndex)
                        }
                        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                            attachment.fileSize = cursor.getLong(sizeIndex).toString()
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            attachment
        }.toMutableList()
    }

    @JvmStatic
    fun drawableResToAttachmentList(
        context: Context?,
        @DrawableRes drawableResList: MutableList<Int>?
    ): MutableList<AttachmentBean>? {
        if (CollectionUtil.isEmpty(drawableResList)) {
            return null
        }
        if (context == null) {
            return null
        }

        return drawableResList?.map { resId ->
            val attachment = AttachmentBean()
            attachment.path = DrawableUtil.resourceToBase64(context, resId)
            try {
                attachment.fileName = context.resources.getResourceEntryName(resId)
                val extension = getUrlFileExtensionName(attachment.fileName)
                if (!TextUtils.isEmpty(extension) && ConstantsHelper.IMAGE_TYPE.contains(extension)) {
                    attachment.fileType = AttachmentTypeEnum.IMAGE.typeValue
                } else if ((!TextUtils.isEmpty(extension)) && ConstantsHelper.VIDEO_TYPE.contains(
                        extension
                    )
                ) {
                    attachment.fileType = AttachmentTypeEnum.VIDEO.typeValue
                } else if ((!TextUtils.isEmpty(extension)) && ConstantsHelper.AUDIO_TYPE.contains(
                        extension
                    )
                ) {
                    attachment.fileType = AttachmentTypeEnum.AUDIO.typeValue
                } else {
                    attachment.fileType = AttachmentTypeEnum.FILE.typeValue
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            attachment
        }?.toMutableList()
    }

    @JvmStatic
    fun drawableResToAttachmentList(@DrawableRes drawableResList: MutableList<Int>?): MutableList<AttachmentBean>? {
        return drawableResToAttachmentList(Config.getInstance().application, drawableResList)
    }

    /**
     * 解析逗号拼接的 ID 串（忽略空白与空段）。
     */
    @JvmStatic
    fun parseIds(idsCsv: String?): MutableList<String?> {
        if (TextUtils.isEmpty(idsCsv)) {
            return mutableListOf()
        }
        return idsCsv!!.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
    }

    /**
     * 规范化 ID 集合：去空、去空白；保持顺序去重。
     */
    @JvmStatic
    fun normalizeIds(ids: MutableList<String>?): MutableList<String> {
        if (ids.isNullOrEmpty()) {
            return mutableListOf()
        }
        val result: MutableList<String> = ArrayList(ids.size)
        for (id in ids) {
            val trimmed = id.trim { it <= ' ' }
            if (trimmed.isEmpty() || result.contains(trimmed)) {
                continue
            }
            result.add(trimmed)
        }
        return result
    }

    /** 附件本地主键集合；空列表返回 emptyList，便于业务直接存库。  */
    @JvmStatic
    fun getIdList(attachmentList: MutableList<AttachmentBean>?): MutableList<String> {
        if (attachmentList.isNullOrEmpty()) {
            return mutableListOf()
        }
        return attachmentList.map { it.mobileId }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableList()
    }

    @JvmStatic
    fun getIds(attachmentList: MutableList<AttachmentBean>?, delimiter: String?): String {
        val ids = getIdList(attachmentList)
        if (ids.isEmpty()) {
            return ""
        }
        val sep = if (TextUtils.isEmpty(delimiter)) "," else delimiter!!
        return ids.joinToString(sep)
    }

    @JvmStatic
    fun getIds(attachmentList: MutableList<AttachmentBean>?): kotlin.String {
        return getIds(attachmentList, ",")
    }

    /** 服务端 fileId 集合  */
    @JvmStatic
    fun getFileIdList(attachmentList: MutableList<AttachmentBean>?): MutableList<kotlin.String?> {
        if (attachmentList.isNullOrEmpty()) {
            return mutableListOf<kotlin.String?>()
        }
        return attachmentList.mapNotNull { it?.fileId }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableList()
    }

    @JvmStatic
    fun getFileIds(
        attachmentList: MutableList<AttachmentBean>?,
        delimiter: String?
    ): String {
        val ids = getFileIdList(attachmentList)
        if (ids.isEmpty()) {
            return ""
        }
        val sep = if (TextUtils.isEmpty(delimiter)) "," else delimiter!!
        return ids.joinToString(sep)
    }

    @JvmStatic
    fun getFileIds(attachmentList: MutableList<AttachmentBean>?): kotlin.String {
        return getFileIds(attachmentList, ",")
    }

    /**
     * 根据uri获取文件类型
     * 
     * @param context 上下文
     * @param uri     文件uri
     * @return 文件类型
     */
    @JvmStatic
    fun getAttachmentTypeByUri(context: Context?, uri: Uri): AttachmentTypeEnum {
        if (context == null) {
            return AttachmentTypeEnum.FILE
        }
        val contentResolver = context.contentResolver ?: return AttachmentTypeEnum.FILE
        // 获取文件MIME类型
        val mimeType = contentResolver.getType(uri)
        // 根据MIME类型判断文件类别
        if (isImageType(mimeType)) {
            return AttachmentTypeEnum.IMAGE
        } else if (isVideoType(mimeType)) {
            return AttachmentTypeEnum.VIDEO
        } else if (isAudioType(mimeType)) {
            return AttachmentTypeEnum.AUDIO
        } else {
            return AttachmentTypeEnum.FILE
        }
    }

    /**
     * 获取 Uri 持久化读权限。
     * 
     * @return 是否授予成功。未携带 FLAG_GRANT_PERSISTABLE_URI_PERMISSION 的选择结果会失败
     */
    @JvmStatic
    fun takeUriPermission(context: Context?, uri: Uri?): Boolean {
        if (uri == null || context == null) {
            return false
        }
        val contentResolver = context.contentResolver ?: return false
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    /**
     * 获取 Uri 持久化读权限。
     * 
     * @return 列表中的 Uri 是否全部授予成功
     */
    @JvmStatic
    fun takeUriPermission(context: Context?, uriList: MutableList<Uri>?): Boolean {
        if (uriList == null || uriList.isEmpty() || context == null) {
            return false
        }
        val contentResolver = context.contentResolver ?: return false
        var allGranted = true
        for (uri in uriList) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                e.printStackTrace()
                allGranted = false
            }
        }
        return allGranted
    }

    @JvmStatic
    fun releaseUriPermission(context: Context?, uriList: MutableList<Uri?>?) {
        //释放Uri持久化权限
        if (uriList.isNullOrEmpty()) {
            return
        }
        if (context == null) {
            return
        }
        val contentResolver = context.contentResolver ?: return
        try {
            val uriPermissionList = contentResolver.persistedUriPermissions
            if (uriPermissionList.isEmpty()) {
                return
            }
            for (uri in uriList) {
                for (uriPermission in uriPermissionList) {
                    if (uri != null && uri == uriPermission.uri) {
                        contentResolver.releasePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @JvmStatic
    fun releaseUriPermission(context: Context?, uri: Uri?) {
        //释放Uri持久化权限
        if (uri == null) {
            return
        }
        if (context == null) {
            return
        }
        val contentResolver = context.contentResolver ?: return
        try {
            val uriPermissionList = contentResolver.persistedUriPermissions
            if (CollectionUtil.isEmpty(uriPermissionList)) {
                return
            }
            for (uriPermission in uriPermissionList) {
                if (uri == uriPermission.uri) {
                    contentResolver.releasePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @JvmStatic
    fun isImageType(mineType: kotlin.String?): Boolean {
        if (TextUtils.isEmpty(mineType)) {
            return false
        }
        return mineType!!.startsWith("image/") || mineType.startsWith("IMAGE/") || ConstantsHelper.IMAGE_TYPE.contains(
            mineType
        )
    }

    @JvmStatic
    fun isVideoType(mineType: kotlin.String?): Boolean {
        if (TextUtils.isEmpty(mineType)) {
            return false
        }
        return mineType!!.startsWith("video/") || mineType.startsWith("VIDEO/") || ConstantsHelper.VIDEO_TYPE.contains(
            mineType
        )
    }

    @JvmStatic
    fun isAudioType(mineType: kotlin.String?): Boolean {
        if (TextUtils.isEmpty(mineType)) {
            return false
        }
        return mineType!!.startsWith("audio/") || mineType.startsWith("AUDIO/") || ConstantsHelper.AUDIO_TYPE.contains(
            mineType
        )
    }

    @JvmStatic
    fun getMediaType(context: Context?, path: kotlin.String?): AttachmentTypeEnum? {
        return getMediaType(context, null, path)
    }

    /**
     * 根据文件类型、文件地址获取文件类型
     * 
     * @param context  上下文
     * @param fileType 文件类型 获取对应的枚举
     * @param path     文件地址，可能是网络地址，可能是uri可能是绝对地址
     * @return 文件类型枚举
     */
    @JvmStatic
    fun getMediaType(
        context: Context?,
        fileType: kotlin.String?,
        path: kotlin.String?
    ): AttachmentTypeEnum? {
        if (!TextUtils.isEmpty(fileType)) {
            return AttachmentTypeEnum.getMediaType(fileType)
        }

        if (TextUtils.isEmpty(path)) {
            return null
        }

        if (isHttp(path)) {
            return classifyByMimeOrExtension(getMimeType(path), path)
        } else if (isContentUri(path)) {
            if (context == null || context.contentResolver == null) {
                return null
            }
            val uri: Uri
            try {
                uri = Uri.parse(path)
            } catch (e: Exception) {
                e.printStackTrace()
                return null
            }
            val type = context.contentResolver.getType(uri)
            return classifyByMimeOrExtension(type, path)
        } else {
            return classifyByExtension(path)
        }
    }

    private fun classifyByMimeOrExtension(
        mimeType: String?,
        path: String?
    ): AttachmentTypeEnum {
        if (isImageType(mimeType)) {
            return AttachmentTypeEnum.IMAGE
        } else if (isVideoType(mimeType)) {
            return AttachmentTypeEnum.VIDEO
        } else if (isAudioType(mimeType)) {
            return AttachmentTypeEnum.AUDIO
        }
        return classifyByExtension(path)
    }

    private fun classifyByExtension(path: String?): AttachmentTypeEnum {
        val extension = getUrlFileExtensionName(path)
        if (TextUtils.isEmpty(extension)) {
            return AttachmentTypeEnum.FILE
        }
        if (ConstantsHelper.IMAGE_TYPE.contains(extension)) {
            return AttachmentTypeEnum.IMAGE
        } else if (ConstantsHelper.VIDEO_TYPE.contains(extension)) {
            return AttachmentTypeEnum.VIDEO
        } else if (ConstantsHelper.AUDIO_TYPE.contains(extension)) {
            return AttachmentTypeEnum.AUDIO
        }
        return AttachmentTypeEnum.FILE
    }

    @JvmStatic
    fun viewFile(mContext: Context, path: String?) {
        try {
            if (TextUtils.isEmpty(path)) {
                Toast.makeText(mContext, "文件地址不存在或已删除！", Toast.LENGTH_SHORT).show()
                return
            }
            if (isHttp(path)) {
                viewUrlFile(mContext, path!!)
            } else if (isContentUri(path)) {
                viewUriFile(mContext, path!!)
            } else {
                viewAbsoluteFile(mContext, path!!)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(mContext, "此文件暂不支持预览！", Toast.LENGTH_SHORT).show()
        }
    }

    @JvmStatic
    fun isHttp(path: kotlin.String?): Boolean {
        if (TextUtils.isEmpty(path)) {
            return false
        }
        return path!!.startsWith("http://") || path.startsWith("https://") || path.startsWith("HTTP://") || path.startsWith(
            "HTTPS://"
        )
    }

    @JvmStatic
    fun isContentUri(uriString: String?): Boolean {
        if (TextUtils.isEmpty(uriString)) {
            return false
        }
        try {
            val uri = Uri.parse(uriString)
            return uri != null && "content".equals(uri.scheme, ignoreCase = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }

    private fun viewUrlFile(mContext: Context, url: kotlin.String) {
        try {
            val mediaType = getMediaType(mContext, null, url)
            if (mediaType == AttachmentTypeEnum.IMAGE) {
                openPreviewPaths(mContext, url)
            } else if (mediaType == AttachmentTypeEnum.VIDEO) {
                openVideo(mContext, url, url)
            } else if (mediaType == AttachmentTypeEnum.AUDIO) {
                openWithViewIntent(mContext, url.toUri(), getMimeType(url))
            } else {
                MenuDialog<PopupWindowBean<*>?>(mContext)
                    .setData("下载", "下载并预览")
                    .setOnOptionBottomMenuClickListener(
                        OnOptionBottomMenuClickListener { dialog, _, pos ->
                            dialog?.dismiss()
                            val host = AppManager.getAppManager().currentActivity()
                            if (host != null && !host.isFinishing && !host.isDestroyed) {
                                val downloadScope = (host as? LifecycleOwner)?.lifecycleScope
                                    ?: CoroutineScope(Dispatchers.Main.immediate)
                                downloadScope.launch {
                                    try {
                                        val config = DownloadConfig.Builder(host, url)
                                            .setShowToast(false)
                                            .build()
                                        val file =
                                            DownloadClient.getInstance().downloadAwait(config)
                                        if (!isContextAlive(mContext)) return@launch
                                        if (pos == 1) {
                                            viewAbsoluteFile(mContext, file.absolutePath)
                                        } else {
                                            Toast.makeText(mContext, "下载完成", Toast.LENGTH_SHORT)
                                                .show()
                                        }
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (throwable: Throwable) {
                                        LogUtil.logger(TAG, "下载出现错误: $throwable")
                                        if (isContextAlive(mContext)) {
                                            Toast.makeText(
                                                mContext,
                                                "文件预览出现错误",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                            }
                        }
                    )
                    .builder()
                    .show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(mContext, "未找到可以打开此类文件的应用", Toast.LENGTH_SHORT).show()
        }
    }

    private fun viewAbsoluteFile(mContext: Context, absolutePath: String) {
        val fileName = getFileNameByUrl(absolutePath)
        val mediaType = getMediaType(mContext, null, absolutePath)
        if (mediaType == AttachmentTypeEnum.IMAGE) {
            openPreviewPaths(mContext, absolutePath)
        } else if (mediaType == AttachmentTypeEnum.VIDEO) {
            openVideo(mContext, absolutePath, fileName)
        } else {
            try {
                val file = File(absolutePath)
                if (!file.exists()) {
                    Toast.makeText(mContext, "文件不存在或已被删除！", Toast.LENGTH_SHORT).show()
                    return
                }
                val apkFileUri = FileProvider.getUriForFile(
                    mContext,
                    mContext.packageName + ".FileProvider",
                    file
                )
                openWithViewIntent(mContext, apkFileUri, getMimeType(absolutePath))
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(mContext, "未找到可以打开此类文件的应用", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun viewUriFile(mContext: Context, uriPath: String) {
        try {
            val uri = uriPath.toUri()
            val mediaType = getMediaType(mContext, null, uriPath)
            if (mediaType == AttachmentTypeEnum.IMAGE) {
                openPreviewUris(mContext, uri)
            } else if (mediaType == AttachmentTypeEnum.VIDEO) {
                openVideo(mContext, uriPath, uriPath)
            } else {
                val type = mContext.getContentResolver().getType(uri)
                openWithViewIntent(
                    mContext,
                    uri,
                    if (TextUtils.isEmpty(type)) getMimeType(uriPath) else type
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(mContext, "未找到可以打开此类文件的应用", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openWithViewIntent(context: Context, uri: Uri?, mimeType: String?) {
        val intent = Intent(Intent.ACTION_VIEW)
        intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        intent.setDataAndType(uri, if (TextUtils.isEmpty(mimeType)) "*/*" else mimeType)
        context.startActivity(intent)
    }

    private fun isContextAlive(context: Context?): Boolean {
        if (context !is Activity) {
            return context != null
        }
        return !context.isFinishing && !context.isDestroyed
    }

    private fun openPreviewPaths(context: Context, path: String?) {
        if (path.isNullOrEmpty()) return
        val launcher = previewLauncher()
        if (launcher == null) {
            toastPreviewMissing(context)
            return
        }
        launcher.showPaths(context, mutableListOf(path))
    }

    private fun openPreviewUris(context: Context, uri: Uri) {
        val launcher = previewLauncher()
        if (launcher == null) {
            toastPreviewMissing(context)
            return
        }
        launcher.showUris(context, mutableListOf(uri))
    }

    private fun openVideo(context: Context, path: String, title: String?) {
        val launcher = videoLauncher()
        if (launcher == null) {
            toastVideoMissing(context)
            return
        }
        launcher.show(context, path, title)
    }

    private fun getMimeType(url: String?): String {
        val extension = getUrlFileExtensionName(url)
        if (extension.isNotNullOrBlank()) {
            val mimeType = MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(extension.lowercase())
            if (mimeType.isNotNullOrBlank()) {
                return mimeType!!
            }
        }
        return "*/*"
    }
}
