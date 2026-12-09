package io.coderf.arklab.media.helper

import android.Manifest

/**
 * 媒体权限常量（按 API 分档，供 [io.coderf.arklab.media.MediaHelper] 申请使用）。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2024/10/25 13:53
 * @updated 2026/12/7 拍照与录像权限拆分（拍照不再申请 RECORD_AUDIO）
 */
object ConstantsHelper {

    /** API < 30：仅拍照（相机 + 写存储，不含录音） */
    @JvmField
    val PERMISSIONS_CAMERA_PHOTO = arrayOf(
        Manifest.permission.CAMERA,
        Manifest.permission.WRITE_EXTERNAL_STORAGE,
    )

    /** API 30+：仅拍照 */
    @JvmField
    val PERMISSIONS_CAMERA_PHOTO_R = arrayOf(
        Manifest.permission.CAMERA,
    )

    /** API < 30：录像（相机 + 录音 + 写存储） */
    @JvmField
    val PERMISSIONS_CAMERA = arrayOf(
        Manifest.permission.CAMERA,
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.WRITE_EXTERNAL_STORAGE,
    )

    /** API 30+：录像（相机 + 录音） */
    @JvmField
    val PERMISSIONS_CAMERA_R = arrayOf(
        Manifest.permission.CAMERA,
        Manifest.permission.RECORD_AUDIO,
    )

    /** API ≤ 32：读外部存储 */
    @JvmField
    val PERMISSIONS_READ = arrayOf(
        Manifest.permission.READ_EXTERNAL_STORAGE,
    )

    /** API 33：读图片 */
    @JvmField
    val PERMISSIONS_IMAGE_READ_TIRAMISU = arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
    )

    /** API 33：读视频 */
    @JvmField
    val PERMISSIONS_VIDEO_READ_TIRAMISU = arrayOf(
        Manifest.permission.READ_MEDIA_VIDEO,
    )

    /** API 33：读音频 */
    @JvmField
    val PERMISSIONS_AUDIT_READ_TIRAMISU = arrayOf(
        Manifest.permission.READ_MEDIA_AUDIO,
    )

    /** API 34+：读图片（含部分授权） */
    @JvmField
    val PERMISSIONS_IMAGE_READ_UPSIDE_DOWN_CAKE = arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
    )

    /** API 34+：读视频（含部分授权） */
    @JvmField
    val PERMISSIONS_VIDEO_READ_UPSIDE_DOWN_CAKE = arrayOf(
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
    )

    /** API 33：图片+视频混合选择 */
    @JvmField
    val PERMISSIONS_MEDIA_READ_TIRAMISU = arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO,
    )

    /** API 34+：图片+视频混合选择（含部分授权） */
    @JvmField
    val PERMISSIONS_MEDIA_READ_UPSIDE_DOWN_CAKE = arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
    )

    /** 拍照写入 EXIF 经纬度/海拔时使用的定位权限（与相机/相册权限配置独立） */
    @JvmField
    val PERMISSIONS_CAPTURE_EXIF_LOCATION = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    )
}
