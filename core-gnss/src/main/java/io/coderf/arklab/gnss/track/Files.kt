package io.coderf.arklab.gnss.track

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import android.text.Spannable
import android.text.SpannableString
import android.text.Spanned
import android.text.TextUtils
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.View
import android.widget.TextView
import androidx.annotation.RequiresApi
import com.google.android.material.textview.MaterialTextView
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.FilenameFilter
import java.io.IOException
import java.io.InputStreamReader
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.util.ArrayList
import java.util.LinkedHashSet
import androidx.core.net.toUri

/**
 * Files 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/1 10:17
 */
class Files private constructor() {

    companion object {
        /**
         * Gets the GPSLogger-specific MIME type to use for a given filename/extension
         */
        @JvmStatic
        fun getMimeTypeFromFileName(fileName: String): String {
            if (fileName.endsWith("kml")) {
                return "application/vnd.google-earth.kml+xml"
            }
            if (fileName.endsWith("gpx")) {
                return "application/gpx+xml"
            }
            if (fileName.endsWith("zip")) {
                return "application/zip"
            }
            if (fileName.endsWith("xml")) {
                return "application/xml"
            }
            if (fileName.endsWith("nmea") || fileName.endsWith("txt")) {
                return "text/plain"
            }
            if (fileName.endsWith("geojson")) {
                return "application/vnd.geo+json"
            }
            if (fileName.endsWith("csv")) {
                return "application/vnd.google-apps.spreadsheet"
            }
            return "application/octet-stream"
        }

        @JvmStatic
        fun fromFolder(folder: File): Array<File> = fromFolder(folder, null)

        @JvmStatic
        fun fromFolder(folder: File, filter: FilenameFilter?): Array<File> {
            if (folder == null || !folder.exists() || folder.listFiles() == null) {
                return emptyArray()
            }
            return if (filter != null) {
                folder.listFiles(filter) ?: emptyArray()
            } else {
                folder.listFiles() ?: emptyArray()
            }
        }

        @JvmStatic
        fun storageFolder(context: Context): File {
            var storageFolder = context.getExternalFilesDir(null)
            if (storageFolder == null) {
                storageFolder = context.filesDir
            }
            return storageFolder
        }

        @JvmStatic
        fun hasSDCard(context: Context): Boolean {
            return context.getExternalFilesDirs(null).size > 1
        }

        @JvmStatic
        fun isAllowedToWriteTo(gpsLoggerFolder: String): Boolean {
            return File(gpsLoggerFolder).canWrite()
        }

        @JvmStatic
        fun getAssetFileAsString(pathToAsset: String, context: Context): String? {
            var `in`: BufferedReader? = null
            try {
                val buf = StringBuilder()
                val iss = context.assets.open(pathToAsset)
                `in` = BufferedReader(InputStreamReader(iss))

                var str: String?
                var isFirst = true
                while (`in`.readLine().also { str = it } != null) {
                    if (isFirst) {
                        isFirst = false
                    } else {
                        buf.append('\n')
                    }
                    buf.append(str)
                }
                return buf.toString()
            } catch (e: IOException) {
                // Log.e(TAG, "Error opening asset " + name);
            } finally {
                try {
                    `in`?.close()
                } catch (e: IOException) {
                    // Log.e(TAG, "Error closing asset " + name);
                }
            }
            return null
        }

        @JvmStatic
        fun reallyExists(gpxFile: File): Boolean {
            return gpxFile.isFile || gpxFile.absoluteFile.exists() || gpxFile.absoluteFile.isFile
        }

        @JvmStatic
        @Throws(FileNotFoundException::class, IOException::class)
        fun copyFile(sourceLocation: File, targetLocation: File) {
            FileInputStream(sourceLocation).use { ins ->
                FileOutputStream(targetLocation).use { out ->
                    val buf = ByteArray(1024)
                    var len: Int
                    while (ins.read(buf).also { len = it } > 0) {
                        out.write(buf, 0, len)
                    }
                }
            }
        }

        @JvmStatic
        fun getBaseName(url: String): String = getBaseName(url.toUri())

        @JvmStatic
        fun getBaseName(data: Uri?): String {
            if (data == null || TextUtils.isEmpty(data.toString())) {
                return ""
            }

            // content:// 等 Uri 可能没有 lastPathSegment；返回空串，不做 !!。
            var baseFileName = data.lastPathSegment ?: return ""
            val pos = baseFileName.lastIndexOf(".")
            if (pos > 0 && pos < baseFileName.length - 1) {
                baseFileName = baseFileName.substring(0, pos)
            }

            return baseFileName
        }

        @JvmStatic
        fun addItemToCacheFile(item: String, cacheKey: String, ctx: Context) {
            val existingList = getListFromCacheFile(cacheKey, ctx)
            val set = LinkedHashSet(existingList)
            set.add(item)
            saveListToCacheFile(ArrayList(set), cacheKey, ctx)
        }

        @JvmStatic
        fun saveListToCacheFile(items: MutableList<String>, cacheKey: String, ctx: Context) {
            try {
                var list = items
                if (list.size > 10) {
                    list = ArrayList(list.subList(1, 11))
                }

                val cacheFile = File(ctx.cacheDir, cacheKey)
                cacheFile.createNewFile()
                FileOutputStream(cacheFile).use { fos ->
                    ObjectOutputStream(fos).use { oos ->
                        oos.writeObject(list)
                    }
                }
            } catch (ioe: Exception) {
            }
        }

        @Suppress("UNCHECKED_CAST")
        @JvmStatic
        fun getListFromCacheFile(cacheKey: String, ctx: Context): ArrayList<String> {
            var items = ArrayList<String>()
            try {
                val cacheFile = File(ctx.cacheDir, cacheKey)
                cacheFile.createNewFile()

                if (cacheFile.length() > 0) {
                    FileInputStream(cacheFile).use { fis ->
                        ObjectInputStream(fis).use { ois ->
                            items = ois.readObject() as ArrayList<String>
                        }
                    }
                }
            } catch (ex: Exception) {
            }
            return items
        }

        /**
         * For a given File URI of the file:// format, get the corresponding Document URI in the content:// format.
         */
        @RequiresApi(Build.VERSION_CODES.R)
        private fun getDocumentUriFromFileUri(context: Context, file: File): Uri {
            var filePath = file.absolutePath
            val volumeName = getVolumeName(context, file)

            filePath = if (volumeName.equals("primary", ignoreCase = true)) {
                filePath.replace(Environment.getExternalStorageDirectory().absolutePath, "")
            } else {
                filePath.replace("/storage/$volumeName", "")
            }

            return DocumentsContract.buildDocumentUri(
                "com.android.externalstorage.documents",
                "$volumeName:$filePath"
            )
        }

        @RequiresApi(Build.VERSION_CODES.R)
        private fun getVolumeName(context: Context, file: File): String {
            var volumeName: String? = null

            val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as StorageManager
            val storageVolumes = storageManager.storageVolumes.toTypedArray()

            for (storageVolume in storageVolumes) {
                val path = file.absolutePath
                val volumePath = storageVolume.directory?.absolutePath ?: continue
                if (path.startsWith(volumePath)) {
                    volumeName = storageVolume.uuid
                    break
                }
            }

            if (volumeName == null) {
                volumeName = "primary"
            }

            return volumeName
        }

        @RequiresApi(Build.VERSION_CODES.R)
        @JvmStatic
        fun setFilePathAsClickableLink(
            context: Context,
            txtFilename: MaterialTextView,
            gpsLoggerFolder: String
        ) {
            txtFilename.setTextIsSelectable(true)
            txtFilename.setSelectAllOnFocus(true)

            val clickSpan: ClickableSpan = object : ClickableSpan() {
                override fun onClick(view: View) {
                    val file = File(gpsLoggerFolder)

                    val convertedUri = getDocumentUriFromFileUri(context, file)
                    val intent = Intent(Intent.ACTION_VIEW)
                    val folderUri = convertedUri.toString().toUri()
                    intent.setDataAndType(folderUri, "vnd.android.document/directory")
                    intent.addCategory(Intent.CATEGORY_DEFAULT)
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, folderUri)

                    context.startActivity(intent)
                }
            }

            val spanText: Spannable = SpannableString(txtFilename.text)
            val text = txtFilename.text.toString()
            spanText.setSpan(
                clickSpan,
                text.indexOf("\n"),
                text.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            txtFilename.setText(spanText, TextView.BufferType.SPANNABLE)
            txtFilename.movementMethod = LinkMovementMethod.getInstance()
        }
    }
}