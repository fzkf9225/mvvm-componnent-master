package io.coderf.arklab.core.utils

import android.annotation.SuppressLint
import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import android.text.TextUtils
import androidx.annotation.NonNull
import androidx.annotation.Nullable
import io.coderf.arklab.core.utils.encode.MD5Util
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.FileWriter
import java.io.FilenameFilter
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.charset.StandardCharsets
import java.text.DecimalFormat
import java.util.ArrayList
import java.util.Collections
import java.util.Date
import java.util.Random

/**
 * 文件工具类，提供文件读写、复制、删除、大小格式化等能力。
 *
 * 上传相关请使用 core-base 的 `FileUploadUtil`。
 *
 * Kotlin 化说明：
 * - `object` + `@JvmStatic` 保持 Java 静态调用契约（`FileUtil.xxx(...)`）。
 * - 对外参数/返回值可空性与失败语义（null / 空串 / 空数组 / false）与 Java 版一致。
 * - 公共 API 不依赖 `!!`；内部在已判空路径上使用安全调用。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/21
 */
object FileUtil {
    private const val TAG = "FileUtils"
    private const val BUFFER_SIZE = 4096
    private const val LARGE_BUFFER_SIZE = 1024 * 1024

    /**
     * 进程级默认目录名。由宿主 Application 或 [setDefaultFolderName] 写入；
     * 调用方传入的 preferredFolderName 优先于该值。
     */
    @Volatile
    private var defaultFolderName: String? = null

    /** 分隔符. */
    const val FILE_EXTENSION_SEPARATOR: String = "."

    /** 获取临时文件 */
    @JvmStatic
    fun getTempFile(url: String?, saveBasePath: String?): File {
        val tempFileName = "TEMP" + MD5Util.md5(url)
        return File(saveBasePath, "$tempFileName.temp.download")
    }

    /**
     * 从 URL 或路径中提取扩展名（取文件名最后一个 `.` 后的部分，忽略 query 和 fragment）。
     * @return 扩展名，无扩展名时返回空字符串
     */
    @JvmStatic
    fun getUrlFileExtensionName(url: String?): String {
        if (url.isNullOrEmpty()) return ""
        var clean = url
        val hash = clean.indexOf('#')
        if (hash >= 0) clean = clean.substring(0, hash)
        val query = clean.indexOf('?')
        if (query >= 0) clean = clean.substring(0, query)
        val slash = maxOf(clean.lastIndexOf('/'), clean.lastIndexOf('\\'))
        val name = if (slash >= 0) clean.substring(slash + 1) else clean
        val dot = name.lastIndexOf('.')
        if (dot < 0 || dot >= name.length - 1) return ""
        return name.substring(dot + 1)
    }

    /** 读取文件全部字节内容。读取失败返回空数组。 */
    @JvmStatic
    fun getFileToByte(file: File?): ByteArray {
        if (file == null || !file.isFile) return ByteArray(0)
        return try {
            FileInputStream(file).use { input ->
                ByteArrayOutputStream().use { output ->
                    val buffer = ByteArray(LARGE_BUFFER_SIZE)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                    }
                    output.toByteArray()
                }
            }
        } catch (ex: Exception) {
            ex.printStackTrace()
            ByteArray(0)
        }
    }

    /** 判断SD卡是否可用 */
    @JvmStatic
    fun hasSdcard(): Boolean {
        val status = Environment.getExternalStorageState()
        return Environment.MEDIA_MOUNTED == status
    }

    /** 将 Bitmap 保存为 JPEG 文件到外部存储目录。失败返回 null */
    @JvmStatic
    fun getFile(bitmap: Bitmap?, fileName: String?): File? {
        if (bitmap == null || fileName == null) return null
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, baos)
        val file = File(Environment.getExternalStorageDirectory().toString() + fileName)
        try {
            val result = file.createNewFile()
            if (!result) return null
            FileOutputStream(file).use { fos ->
                ByteArrayInputStream(baos.toByteArray()).use { input ->
                    val b = ByteArray(1024 * 100)
                    var x: Int
                    while (input.read(b).also { x = it } != -1) {
                        fos.write(b, 0, x)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return file
    }

    /** 将输入流保存到指定路径（从头写入）。方法内会关闭流；失败返回 null */
    @JvmStatic
    fun saveFile(filePath: String?, inputStream: InputStream?): File? {
        if (filePath == null || inputStream == null) return null
        var file: File? = null
        try {
            file = File(filePath)
            if (!file.exists()) {
                file.createNewFile()
            }
            val fileReader = ByteArray(BUFFER_SIZE)
            FileOutputStream(file).use { outputStream ->
                while (true) {
                    val read = inputStream.read(fileReader)
                    if (read == -1) break
                    outputStream.write(fileReader, 0, read)
                }
                outputStream.flush()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            try {
                inputStream.close()
            } catch (ignored: Exception) {
            }
        }
        return file
    }

    /** 断点续传：从指定偏移位置写入输入流内容。方法内会关闭流；失败返回 null */
    @JvmStatic
    fun saveFile(filePath: String?, start: Long, inputStream: InputStream?): File? {
        if (filePath == null || inputStream == null) return null
        var file: File? = null
        try {
            file = File(filePath)
            RandomAccessFile(filePath, "rw").use { raf ->
                val fileReader = ByteArray(BUFFER_SIZE)
                raf.seek(start)
                while (true) {
                    val read = inputStream.read(fileReader)
                    if (read == -1) break
                    raf.write(fileReader, 0, read)
                }
            }
        } catch (e: IOException) {
            e.printStackTrace()
        } finally {
            try {
                inputStream.close()
            } catch (ignored: Exception) {
            }
        }
        return file
    }

    /** 保存 Bitmap 到指定路径，返回路径；失败仍返回目标路径（与历史一致） */
    @JvmStatic
    fun saveBitmap(path: String?, image: Bitmap?): String? {
        if (TextUtils.isEmpty(path)) return null
        val appDir = File(path!!)
        if (!appDir.exists()) {
            appDir.mkdirs()
        }
        val fileName = getNoRepeatFileName(appDir, "IMG_", ".jpg")
        val imageDir = File(appDir, "$fileName.jpg")
        try {
            FileOutputStream(imageDir).use { fos ->
                image?.compress(Bitmap.CompressFormat.JPEG, 100, fos)
                fos.flush()
            }
        } catch (e: FileNotFoundException) {
            e.printStackTrace()
        } catch (e: IOException) {
            e.printStackTrace()
        }
        return imageDir.absolutePath
    }

    @JvmStatic
    fun renameFile(oldPath: String?, newPath: String?): Boolean {
        if (oldPath?.isEmpty() == true ||newPath?.isEmpty() == true) return false
        val oldFile = File(oldPath!!)
        val newFile = File(newPath!!)
        if (newFile.exists()) return false
        return oldFile.renameTo(newFile)
    }

    /** 获取 basePath 下不重复的文件名（不带后缀） */
    @JvmStatic
    fun getNoRepeatFileName(basePath: String?, prefix: String?, extension: String?): String {
        if (basePath?.isNotBlank() == true) {
            return StringUtil.getUUID() + ".tmp"
        }
        val baseFile = File(basePath!!)
        if (!baseFile.exists()) {
            baseFile.mkdirs()
        }
        val fileName = (prefix ?: "") + DateUtil.dateFormat(
            Date(),
            DateUtil.DATE_TIME_FORMAT
        ) + "_" + Random().nextInt(1000)
        var file = File(baseFile, fileName + (extension ?: ""))
        var index = 0
        while (file.exists()) {
            index += 1
            file = File(baseFile, fileName + "_" + index + (extension ?: ""))
        }
        return if (index == 0) fileName else fileName + "_" + index
    }

    /** 若存储路径中有重复则自动+1，否则返回原文件名 */
    @JvmStatic
    fun autoRenameFileName(baseSavePath: String?, oldName: String?): String {
        var name = oldName ?: return ""
        return try {
            if (!name.contains(".")) {
                val parts = name.split("\\.".toRegex())
                name += "." + parts[parts.size - 1]
            }
            val filePath = baseSavePath + File.separator + name
            val file = File(filePath)
            if (!file.exists()) return name
            var count = 1
            while (true) {
                val split = name.split("\\.".toRegex())
                val newFileName = split[0] + count + "." + split[split.size - 1]
                val newFilePath = baseSavePath + File.separator + newFileName
                if (!File(newFilePath).exists()) return newFileName
                count++
            }
        } catch (exception: Exception) {
            exception.printStackTrace()
            name
        } as String
    }

    @JvmStatic
    fun getNoRepeatFileName(basePath: File?, prefix: String?, extension: String?): String {
        val base = basePath ?: return ""
        if (!base.exists()) {
            base.mkdirs()
        }
        val fileName = (prefix ?: "") + DateUtil.dateFormat(
            Date(),
            DateUtil.DATE_TIME_FORMAT
        ) + "_" + Random().nextInt(1000)
        var file = File(base, fileName + (extension ?: ""))
        var index = 0
        while (file.exists()) {
            index += 1
            file = File(base, fileName + "_" + index + (extension ?: ""))
        }
        return if (index == 0) fileName else fileName + "_" + index
    }

    @JvmStatic
    @Throws(IOException::class)
    fun readFile(filePath: String?): String? = readFile(filePath, "utf-8")

    @JvmStatic
    @Throws(IOException::class)
    fun readFile(filePath: String?, charsetName: String?): String? {
        if (TextUtils.isEmpty(filePath)) return null
        val charset = if (TextUtils.isEmpty(charsetName)) "utf-8" else charsetName!!
        val file = File(filePath!!)
        if (!file.isFile) return null
        val fileContent = StringBuilder()
        BufferedReader(InputStreamReader(FileInputStream(file), charset)).use { reader ->
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                if (fileContent.isNotEmpty()) {
                    fileContent.append("\r\n")
                }
                fileContent.append(line)
            }
        }
        return fileContent.toString()
    }

    @JvmStatic
    @Throws(IOException::class)
    fun readFileToList(filePath: String?): List<String>? = readFileToList(filePath, "utf-8")

    @JvmStatic
    @Throws(IOException::class)
    fun readFileToList(filePath: String?, charsetName: String?): List<String>? {
        if (TextUtils.isEmpty(filePath)) return null
        val charset = if (TextUtils.isEmpty(charsetName)) "utf-8" else charsetName!!
        val file = File(filePath!!)
        if (!file.isFile) return null
        val fileContent = ArrayList<String>()
        BufferedReader(InputStreamReader(FileInputStream(file), charset)).use { reader ->
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                fileContent.add(line!!)
            }
        }
        return fileContent
    }

    @JvmStatic
    @Throws(IOException::class)
    fun writeFile(filePath: String?, content: String?, append: Boolean): Boolean {
        if (TextUtils.isEmpty(filePath) || TextUtils.isEmpty(content)) return false
        createFile(filePath)
        FileWriter(filePath!!, append).use { fileWriter ->
            fileWriter.write(content!!)
            fileWriter.flush()
        }
        return true
    }

    @JvmStatic
    @Throws(IOException::class)
    fun writeFile(filePath: String?, stream: InputStream?): Boolean =
        writeFile(filePath, stream, false)

    @JvmStatic
    @Throws(IOException::class)
    fun writeFile(filePath: String?, stream: InputStream?, append: Boolean): Boolean {
        if (TextUtils.isEmpty(filePath)) throw NullPointerException("filePath is Empty")
        if (stream == null) throw NullPointerException("InputStream is null")
        return writeFile(File(filePath!!), stream, append)
    }

    @JvmStatic
    @Throws(IOException::class)
    fun writeFile(file: File?, stream: InputStream?): Boolean =
        writeFile(file, stream, false)

    @JvmStatic
    @Throws(IOException::class)
    fun writeFile(file: File?, stream: InputStream?, append: Boolean): Boolean {
        if (file == null) throw NullPointerException("file = null")
        if (stream == null) throw NullPointerException("InputStream is null")
        createFile(file)
        FileOutputStream(file, append).use { out ->
            val data = ByteArray(BUFFER_SIZE)
            var length: Int
            while (stream.read(data).also { length = it } != -1) {
                out.write(data, 0, length)
            }
            out.flush()
        }
        try {
            stream.close()
        } catch (e: IOException) {
            e.printStackTrace()
        }
        return true
    }

    @JvmStatic
    @Throws(IOException::class)
    fun copyFile(sourceFilePath: String?, destFilePath: String?): Boolean {
        if (TextUtils.isEmpty(sourceFilePath) || TextUtils.isEmpty(destFilePath)) return false
        val inputStream = FileInputStream(sourceFilePath!!)
        return writeFile(destFilePath, inputStream)
    }

    @JvmStatic
    fun getFileNameList(dirPath: String?, fileFilter: FilenameFilter?): List<String> {
        if (fileFilter == null) return getFileNameList(dirPath)
        if (TextUtils.isEmpty(dirPath)) return emptyList()
        val dir = File(dirPath!!)
        val files = dir.listFiles(fileFilter) ?: return emptyList()
        val conList = ArrayList<String>()
        for (file in files) {
            if (file.isFile) conList.add(file.name)
        }
        return conList
    }

    @JvmStatic
    fun getFileNameList(dirPath: String?): List<String> {
        if (TextUtils.isEmpty(dirPath)) return emptyList()
        val dir = File(dirPath!!)
        val files = dir.listFiles() ?: return emptyList()
        val conList = ArrayList<String>()
        for (file in files) {
            if (file.isFile) conList.add(file.name)
        }
        return conList
    }

    @JvmStatic
    fun getFileNameList(dirPath: String?, extension: String?): List<String> {
        if (TextUtils.isEmpty(dirPath)) return emptyList()
        val dir = File(dirPath!!)
        val files = dir.listFiles { _, filename ->
            filename.indexOf("." + (extension ?: "")) > 0
        } ?: return emptyList()
        val conList = ArrayList<String>()
        for (file in files) {
            if (file.isFile) conList.add(file.name)
        }
        return conList
    }

    /** 去掉 URL 的 query / fragment */
    private fun stripUrlQueryAndFragment(path: String): String {
        var p = path
        val query = p.indexOf('?')
        if (query >= 0) p = p.substring(0, query)
        val fragment = p.indexOf('#')
        if (fragment >= 0) p = p.substring(0, fragment)
        return p
    }

    /** 获得文件的扩展名；没有扩展名返回 ""；空路径返回原值 */
    @JvmStatic
    fun getFileExtension(filePath: String?): String? {
        if (TextUtils.isEmpty(filePath)) return filePath
        val path = stripUrlQueryAndFragment(filePath!!)
        val extenPosi = path.lastIndexOf(FILE_EXTENSION_SEPARATOR)
        val filePosi = maxOf(path.lastIndexOf('/'), path.lastIndexOf(File.separatorChar))
        if (extenPosi == -1) return ""
        return if (filePosi >= extenPosi) "" else path.substring(extenPosi + 1)
    }

    /** 获取路径的最后一段；路径为空返回 null */
    @JvmStatic
    fun getLastPath(path: String?): String? {
        if (TextUtils.isEmpty(path)) return null
        val pathArr = path!!.split(File.separator)
        if (pathArr.isEmpty()) return null
        if (pathArr.size == 1) return pathArr[0]
        if (File.separator == pathArr[pathArr.size - 1]) return pathArr[pathArr.size - 2]
        return pathArr[pathArr.size - 1]
    }

    @JvmStatic
    fun getLastPath(path: String?, defaultPath: String?): String? {
        if (TextUtils.isEmpty(path)) return defaultPath
        val pathArr = path!!.split(File.separator)
        if (pathArr.isEmpty()) return defaultPath
        if (pathArr.size == 1) return pathArr[0]
        if (File.separator == pathArr[pathArr.size - 1]) {
            return if (TextUtils.isEmpty(pathArr[pathArr.size - 2])) defaultPath else pathArr[pathArr.size - 2]
        }
        return if (TextUtils.isEmpty(pathArr[pathArr.size - 1])) defaultPath else pathArr[pathArr.size - 1]
    }

    @JvmStatic
    fun getDefaultBasePath(context: Context?): String =
        getDefaultBasePath(context, null)

    /**
     * 设置进程级默认目录名。空串会清掉全局值，后续回退到包名最后一段。
     * 控件或调用方传入的 preferredFolderName 仍然优先。
     */
    @JvmStatic
    fun setDefaultFolderName(folderName: String?) {
        defaultFolderName = folderName?.trim()?.takeIf { it.isNotEmpty() }
    }

    /**
     * 当前进程级默认目录名；未配置时返回 null。
     */
    @JvmStatic
    fun getDefaultFolderName(): String? = defaultFolderName

    /**
     * 解析默认目录名，优先级：
     * 1. 调用方传入的 [preferredFolderName]
     * 2. [setDefaultFolderName] 写入的全局目录名
     * 3. 包名最后一段，例如 `cn.com.uacs.dlap.serm` → `serm`
     */
    @JvmStatic
    fun getDefaultBasePath(context: Context?, preferredFolderName: String?): String {
        return resolveDefaultBasePath(context?.packageName, preferredFolderName)
    }

    /**
     * 与 [getDefaultBasePath] 相同的解析规则，便于在无 Context 场景复用。
     */
    @JvmStatic
    fun resolveDefaultBasePath(packageName: String?, preferredFolderName: String?): String {
        val preferred = preferredFolderName?.trim().orEmpty()
        if (preferred.isNotEmpty()) {
            return preferred
        }
        val global = defaultFolderName
        if (!global.isNullOrEmpty()) {
            return global
        }
        return resolvePackageFolderName(packageName)
    }

    /**
     * 从包名取应用目录标识：使用最后一段，避免落到 `cn` / `com` 这类前缀。
     */
    @JvmStatic
    fun resolvePackageFolderName(packageName: String?): String {
        if (packageName.isNullOrBlank()) {
            return ""
        }
        val parts = packageName.split('.')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return parts.lastOrNull().orEmpty()
    }

    @JvmStatic
    fun notifyGallery(context: Context?, file: File?) {
        if (file == null || !file.exists()) return
        if (context == null) return
        MediaScannerConnection.scanFile(
            context,
            arrayOf(file.absolutePath),
            null
        ) { path, _ -> CoreLogger.d(TAG, "相册扫描完成：$path") }
    }

    @JvmStatic
    fun getDefaultDownloadDir(context: Context): String =
        getDefaultDownloadDir(context, null)

    /**
     * 应用专属下载目录；可传入业务目录名覆盖默认包名片段。
     * 无需 WRITE_EXTERNAL_STORAGE，兼容 Android 10+。
     */
    @JvmStatic
    fun getDefaultDownloadDir(context: Context, preferredFolderName: String?): String {
        var baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        if (baseDir == null) {
            baseDir = File(context.filesDir, Environment.DIRECTORY_DOWNLOADS)
        }
        val appDir = File(baseDir, getDefaultBasePath(context, preferredFolderName))
        if (!appDir.exists()) {
            appDir.mkdirs()
        }
        val path = appDir.absolutePath
        return if (path.endsWith(File.separator)) path else path + File.separator
    }

    @JvmStatic
    fun createFile(path: String?): Boolean {
        if (TextUtils.isEmpty(path)) return false
        return createFile(File(path!!))
    }

    @JvmStatic
    fun createFile(file: File?): Boolean {
        if (file == null || !makeDirs(getFolderName(file.absolutePath))) {
            return false
        }
        if (!file.exists()) {
            return try {
                file.createNewFile()
            } catch (e: IOException) {
                e.printStackTrace()
                false
            }
        }
        return false
    }

    @JvmStatic
    fun makeDirs(filePath: String?): Boolean {
        if (TextUtils.isEmpty(filePath)) return false
        val folder = File(filePath!!)
        return (folder.exists() && folder.isDirectory) || folder.mkdirs()
    }

    @JvmStatic
    fun makeDirs(dir: File?): Boolean {
        if (dir == null) return false
        return if (dir.exists() && dir.isDirectory) true else dir.mkdirs()
    }

    @JvmStatic
    fun isFileExist(filePath: String?): Boolean {
        if (TextUtils.isEmpty(filePath)) return false
        val file = File(filePath!!)
        return file.exists() && file.isFile
    }

    @JvmStatic
    fun getFileNameWithoutExtension(filePath: String?): String? {
        if (TextUtils.isEmpty(filePath)) return filePath
        val extenPosi = filePath!!.lastIndexOf(FILE_EXTENSION_SEPARATOR)
        val filePosi = filePath.lastIndexOf(File.separator)
        if (filePosi == -1) {
            return if (extenPosi == -1) filePath else filePath.substring(0, extenPosi)
        }
        if (extenPosi == -1) return filePath.substring(filePosi + 1)
        return if (filePosi < extenPosi) filePath.substring(
            filePosi + 1,
            extenPosi
        ) else filePath.substring(filePosi + 1)
    }

    @JvmStatic
    fun getFileName(filePath: String?): String? {
        if (TextUtils.isEmpty(filePath)) return filePath
        val filePosi = filePath!!.lastIndexOf(File.separator)
        return if (filePosi == -1) filePath else filePath.substring(filePosi + 1)
    }

    /**
     * 根据Uri获取文件名
     * @param context 上下文
     * @param uri Uri
     * @return 文件名
     */
    @JvmStatic

    fun getFileName(context: Context, uri: Uri): String? {
        val resolver = context.contentResolver
        resolver.query(uri, null, null, null, null).use { cursor ->
            if (cursor != null && cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) {
                    val name = cursor.getString(index)
                    if (name != null && !name.isEmpty()) {
                        return name
                    }
                }
            }
        }
        return null
    }

    @JvmStatic
    fun getFileNameByUrl(url: String?): String {
        if (TextUtils.isEmpty(url)) return ""
        return try {
            var path = stripUrlQueryAndFragment(url!!)
            var fileName = getFileName(path) ?: ""
            if (!TextUtils.isEmpty(fileName) && fileName.indexOf('%') >= 0) {
                try {
                    fileName = java.net.URLDecoder.decode(fileName, StandardCharsets.UTF_8.name())
                } catch (ignored: Exception) {
                }
            }
            fileName
        } catch (e: Exception) {
            e.printStackTrace()
            ""
        }
    }

    @JvmStatic
    fun getFolderName(filePath: String?): String? {
        if (TextUtils.isEmpty(filePath)) return filePath
        val filePosi = filePath!!.lastIndexOf(File.separator)
        return if (filePosi == -1) "" else filePath.substring(0, filePosi)
    }

    @JvmStatic
    fun isFolderExist(directoryPath: String?): Boolean {
        if (TextUtils.isEmpty(directoryPath)) return false
        val dire = File(directoryPath!!)
        return dire.exists() && dire.isDirectory
    }

    @JvmStatic
    fun deleteFile(path: String?): Boolean {
        if (TextUtils.isEmpty(path)) return true
        return deleteFile(File(path!!))
    }

    @JvmStatic
    fun deleteFile(file: File?): Boolean {
        if (file == null) throw NullPointerException("file is null")
        if (!file.exists()) return true
        if (file.isFile) return file.delete()
        if (!file.isDirectory) return false
        val files = file.listFiles() ?: return true
        for (f in files) {
            if (f.isFile) {
                f.delete()
            } else if (f.isDirectory) {
                deleteFile(f.absolutePath)
            }
        }
        return file.delete()
    }

    @JvmStatic
    fun delete(dir: String?, filter: FilenameFilter?) {
        if (TextUtils.isEmpty(dir)) return
        val file = File(dir!!)
        if (!file.exists()) return
        if (file.isFile) {
            file.delete()
        }
        if (!file.isDirectory) return
        val lists = if (filter != null) file.listFiles(filter) else file.listFiles()
        if (lists == null) return
        for (f in lists) {
            if (f.isFile) {
                f.delete()
            }
        }
    }

    @JvmStatic
    fun getFileSize(path: String?): Long {
        if (TextUtils.isEmpty(path)) return -1
        val file = File(path!!)
        return if (file.exists() && file.isFile) file.length() else -1
    }

    @SuppressLint("Range")
    @JvmStatic
    fun getFileSize(context: Context?, uri: Uri?): Long {
        if (context == null || uri == null) return -1
        var cursor: Cursor? = null
        try {
            cursor = context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )
            if (cursor != null && cursor.moveToFirst()) {
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex >= 0) {
                    val size = cursor.getLong(sizeIndex)
                    CoreLogger.d(TAG, "size:$size")
                    return size
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            cursor?.close()
        }
        return -1
    }

    @JvmStatic
    fun saveFileFromBytes(bytes: ByteArray?, path: String?, fileName: String?): File? {
        if (bytes == null || path == null) return null
        val rootFile = File(path)
        if (!rootFile.exists()) {
            rootFile.mkdirs()
        }
        val outputFile = path + System.currentTimeMillis() + (fileName ?: "")
        var file: File? = null
        try {
            file = File(outputFile)
            BufferedOutputStream(FileOutputStream(file)).use { stream ->
                stream.write(bytes)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return file
    }

    const val K_SIZE: Long = 1024L
    const val M_SIZE: Long = K_SIZE * K_SIZE
    const val G_SIZE: Long = M_SIZE * K_SIZE
    const val T_SIZE: Long = G_SIZE * K_SIZE
    const val B: String = "B"
    const val K: String = "KB"
    const val M: String = "MB"
    const val G: String = "GB"
    const val T: String = "TB"

    /**
     * 将字节大小格式化为带单位字符串（最多两位小数）。
     * 统一入口：缓存大小、附件大小等请都走本方法，勿再各自实现。
     */
    @JvmStatic
    fun formatFileSize(fileSize: Long): String {
        val size = maxOf(0L, fileSize)
        if (size == 0L) return "0$B"
        val df = DecimalFormat("#.##")
        return when {
            size < K_SIZE -> df.format(size.toDouble()) + B
            size < M_SIZE -> df.format(size.toDouble() / K_SIZE) + K
            size < G_SIZE -> df.format(size.toDouble() / M_SIZE) + M
            size < T_SIZE -> df.format(size.toDouble() / G_SIZE) + G
            else -> df.format(size.toDouble() / T_SIZE) + T
        }
    }

    @SuppressLint("Range")
    @JvmStatic
    @Throws(IOException::class)
    fun copyFileToCacheDir(context: Context?, uri: Uri?): File? {
        if (context == null || uri == null) return null
        val contentResolver: ContentResolver = context.contentResolver
        val cursor = contentResolver.query(uri, null, null, null, null)
        var fileName: String? = null
        if (cursor != null && cursor.moveToFirst()) {
            fileName = cursor.getString(cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME))
            cursor.close()
        }
        val tempFile =
            File(context.cacheDir, if (TextUtils.isEmpty(fileName)) "file" else fileName!!)
        tempFile.deleteOnExit()
        val inputStream = contentResolver.openInputStream(uri) ?: return null
        try {
            FileOutputStream(tempFile).use { outputStream ->
                val buffer = ByteArray(BUFFER_SIZE)
                var read: Int
                while (inputStream.read(buffer).also { read = it } != -1) {
                    outputStream.write(buffer, 0, read)
                }
                outputStream.flush()
            }
        } finally {
            inputStream.close()
        }
        return tempFile
    }

    @JvmStatic
    fun isFileNotExist(filePath: String?): Boolean = !isFileExist(filePath)

    @JvmStatic
    fun getDirectorySize(path: String?): Long {
        if (TextUtils.isEmpty(path)) return -1
        val file = File(path!!)
        if (!file.exists()) return -1
        if (file.isFile) return file.length()
        var size = 0L
        val children = file.listFiles() ?: return 0
        for (child in children) {
            size += if (child.isFile) child.length() else getDirectorySize(child.absolutePath)
        }
        return size
    }

    /** 读取文件全部字节（[getFileToByte] 别名）。 */
    @JvmStatic
    fun readBytes(filePath: String?): ByteArray {
        if (TextUtils.isEmpty(filePath)) return ByteArray(0)
        return getFileToByte(File(filePath!!))
    }
}
