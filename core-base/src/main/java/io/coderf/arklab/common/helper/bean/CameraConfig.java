package io.coderf.arklab.common.helper.bean;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;

import kotlin.jvm.Volatile;

/**
 * 自定义相机 {@link io.coderf.arklab.common.activity.CameraActivity} 启动参数。
 *
 * <p>通过 {@link #writeToIntent(Intent)} / {@link #fromIntent(Intent)} 与 Activity 交互，
 * Extra key 仅在本类维护。</p>
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2026/8/27 16:43
 * @updated 2026/12/11 16:34
 */
public class CameraConfig {

    public static final int DEFAULT_MAX_DURATION = 30;
    /** 最短有效录制时长默认值（秒） */
    public static final int DEFAULT_MIN_RECORD_DURATION = 1;

    /** 与 {@link io.coderf.arklab.common.widget.camera.CameraView.Companion.Mode#BUTTON_STATE_BOTH} 一致 */
    public static final int BUTTON_STATE_BOTH = 0x103;
    public static final int BUTTON_STATE_ONLY_CAPTURE = 0x101;
    public static final int BUTTON_STATE_ONLY_RECORDER = 0x102;

    public static final int FACING_BACK = 0;
    public static final int FACING_FRONT = 1;

    public static final String EXTRA_MAX_DURATION = "maxDuration";
    public static final String EXTRA_MIN_RECORD_DURATION = "minRecordDuration";
    public static final String EXTRA_IMAGE_OUTPUT_PATH = "imageOutputPath";
    public static final String EXTRA_VIDEO_OUTPUT_PATH = "videoOutputPath";
    public static final String EXTRA_IMAGE_OUTPUT_FILE_NAME = "imageOutputFileName";
    public static final String EXTRA_VIDEO_OUTPUT_FILE_NAME = "videoOutputFileName";
    public static final String EXTRA_IMAGE_OUTPUT_FILE_MIME_TYPE = "imageOutputFileMimeType";
    public static final String EXTRA_VIDEO_OUTPUT_FILE_MIME_TYPE = "videoOutputFileMimeType";
    public static final String EXTRA_BUTTON_FEATURES = "buttonFeatures";
    public static final String EXTRA_FACING = "facing";
    public static final String EXTRA_SHOW_SWITCH_CAMERA = "showSwitchCamera";
    public static final String EXTRA_SHOW_FLASH = "showFlash";

    /** 结果 Extra：媒体 Uri */
    public static final String RESULT_PATH = "path";
    /** 结果 Extra：image / video */
    public static final String RESULT_MEDIA_TYPE = "mediaType";

    private int maxDuration = DEFAULT_MAX_DURATION;
    private int minRecordDuration = DEFAULT_MIN_RECORD_DURATION;
    @Nullable
    private String imageOutputPath;
    @Nullable
    private String videoOutputPath;
    @Nullable
    private String imageOutputFileName;
    @Nullable
    private String videoOutputFileName;
    @Nullable
    private String imageOutputFileMimeType;
    @Nullable
    private String videoOutputFileMimeType;
    private int buttonFeatures = BUTTON_STATE_BOTH;
    private int facing = FACING_BACK;
    private boolean showSwitchCamera = true;
    private boolean showFlash = true;

    @Volatile
    private static CameraConfig globalDefaults;

    private CameraConfig() {
    }

    public static CameraConfig defaults() {
        return new CameraConfig();
    }

    public static void setGlobalDefaults(@Nullable CameraConfig config) {
        globalDefaults = config == null ? null : config.copy();
    }

    public static CameraConfig getGlobalDefaults() {
        CameraConfig g = globalDefaults;
        return g != null ? g.copy() : defaults();
    }

    public int getMaxDuration() {
        return maxDuration;
    }

    public CameraConfig setMaxDuration(int maxDuration) {
        this.maxDuration = Math.max(1, maxDuration);
        return this;
    }

    /** 最短有效录制时长（秒） */
    public int getMinRecordDuration() {
        return minRecordDuration;
    }

    public CameraConfig setMinRecordDuration(int minRecordDurationSeconds) {
        this.minRecordDuration = Math.max(0, minRecordDurationSeconds);
        return this;
    }

    @Nullable
    public String getImageOutputPath() {
        return imageOutputPath;
    }

    public CameraConfig setImageOutputPath(@Nullable String imageOutputPath) {
        this.imageOutputPath = imageOutputPath;
        return this;
    }

    @Nullable
    public String getVideoOutputPath() {
        return videoOutputPath;
    }

    public CameraConfig setVideoOutputPath(@Nullable String videoOutputPath) {
        this.videoOutputPath = videoOutputPath;
        return this;
    }

    @Nullable
    public String getImageOutputFileName() {
        return imageOutputFileName;
    }

    public CameraConfig setImageOutputFileName(@Nullable String imageOutputFileName) {
        this.imageOutputFileName = imageOutputFileName;
        return this;
    }

    @Nullable
    public String getVideoOutputFileName() {
        return videoOutputFileName;
    }

    public CameraConfig setVideoOutputFileName(@Nullable String videoOutputFileName) {
        this.videoOutputFileName = videoOutputFileName;
        return this;
    }

    @Nullable
    public String getImageOutputFileMimeType() {
        return imageOutputFileMimeType;
    }

    public CameraConfig setImageOutputFileMimeType(@Nullable String imageOutputFileMimeType) {
        this.imageOutputFileMimeType = imageOutputFileMimeType;
        return this;
    }

    @Nullable
    public String getVideoOutputFileMimeType() {
        return videoOutputFileMimeType;
    }

    public CameraConfig setVideoOutputFileMimeType(@Nullable String videoOutputFileMimeType) {
        this.videoOutputFileMimeType = videoOutputFileMimeType;
        return this;
    }

    public int getButtonFeatures() {
        return buttonFeatures;
    }

    public CameraConfig setButtonFeatures(int buttonFeatures) {
        this.buttonFeatures = buttonFeatures;
        return this;
    }

    /** {@link #FACING_BACK} / {@link #FACING_FRONT} */
    public int getFacing() {
        return facing;
    }

    public CameraConfig setFacing(int facing) {
        this.facing = facing == FACING_FRONT ? FACING_FRONT : FACING_BACK;
        return this;
    }

    public CameraConfig facingBack() {
        return setFacing(FACING_BACK);
    }

    public CameraConfig facingFront() {
        return setFacing(FACING_FRONT);
    }

    public boolean isShowSwitchCamera() {
        return showSwitchCamera;
    }

    public CameraConfig setShowSwitchCamera(boolean showSwitchCamera) {
        this.showSwitchCamera = showSwitchCamera;
        return this;
    }

    public boolean isShowFlash() {
        return showFlash;
    }

    public CameraConfig setShowFlash(boolean showFlash) {
        this.showFlash = showFlash;
        return this;
    }

    /** 仅拍照 */
    public CameraConfig captureOnly() {
        return setButtonFeatures(BUTTON_STATE_ONLY_CAPTURE);
    }

    /** 仅录像 */
    public CameraConfig recordOnly() {
        return setButtonFeatures(BUTTON_STATE_ONLY_RECORDER);
    }

    /** 拍照 + 录像 */
    public CameraConfig captureAndRecord() {
        return setButtonFeatures(BUTTON_STATE_BOTH);
    }

    public CameraConfig copy() {
        return defaults()
                .setMaxDuration(maxDuration)
                .setMinRecordDuration(minRecordDuration)
                .setImageOutputPath(imageOutputPath)
                .setVideoOutputPath(videoOutputPath)
                .setImageOutputFileName(imageOutputFileName)
                .setVideoOutputFileName(videoOutputFileName)
                .setImageOutputFileMimeType(imageOutputFileMimeType)
                .setVideoOutputFileMimeType(videoOutputFileMimeType)
                .setButtonFeatures(buttonFeatures)
                .setFacing(facing)
                .setShowSwitchCamera(showSwitchCamera)
                .setShowFlash(showFlash);
    }

    public void writeToIntent(Intent intent) {
        intent.putExtra(EXTRA_MAX_DURATION, maxDuration);
        intent.putExtra(EXTRA_MIN_RECORD_DURATION, minRecordDuration);
        putExtraIfPresent(intent, EXTRA_IMAGE_OUTPUT_PATH, imageOutputPath);
        putExtraIfPresent(intent, EXTRA_VIDEO_OUTPUT_PATH, videoOutputPath);
        putExtraIfPresent(intent, EXTRA_IMAGE_OUTPUT_FILE_NAME, imageOutputFileName);
        putExtraIfPresent(intent, EXTRA_VIDEO_OUTPUT_FILE_NAME, videoOutputFileName);
        putExtraIfPresent(intent, EXTRA_IMAGE_OUTPUT_FILE_MIME_TYPE, imageOutputFileMimeType);
        putExtraIfPresent(intent, EXTRA_VIDEO_OUTPUT_FILE_MIME_TYPE, videoOutputFileMimeType);
        intent.putExtra(EXTRA_BUTTON_FEATURES, buttonFeatures);
        intent.putExtra(EXTRA_FACING, facing);
        intent.putExtra(EXTRA_SHOW_SWITCH_CAMERA, showSwitchCamera);
        intent.putExtra(EXTRA_SHOW_FLASH, showFlash);
    }

    public static CameraConfig fromIntent(@Nullable Intent intent) {
        CameraConfig base = getGlobalDefaults();
        if (intent == null) {
            return base;
        }
        return fromExtras(base, intent.getExtras());
    }

    public static CameraConfig fromBundle(@Nullable Bundle bundle) {
        CameraConfig base = getGlobalDefaults();
        if (bundle == null) {
            return base;
        }
        return fromExtras(base, bundle);
    }

    private static CameraConfig fromExtras(CameraConfig base, @Nullable Bundle extras) {
        if (extras == null) {
            return base;
        }
        if (extras.containsKey(EXTRA_MAX_DURATION)) {
            base.setMaxDuration(extras.getInt(EXTRA_MAX_DURATION, DEFAULT_MAX_DURATION));
        }
        if (extras.containsKey(EXTRA_MIN_RECORD_DURATION)) {
            base.setMinRecordDuration(
                    extras.getInt(EXTRA_MIN_RECORD_DURATION, DEFAULT_MIN_RECORD_DURATION));
        }
        if (extras.containsKey(EXTRA_IMAGE_OUTPUT_PATH)) {
            base.setImageOutputPath(extras.getString(EXTRA_IMAGE_OUTPUT_PATH));
        }
        if (extras.containsKey(EXTRA_VIDEO_OUTPUT_PATH)) {
            base.setVideoOutputPath(extras.getString(EXTRA_VIDEO_OUTPUT_PATH));
        }
        if (extras.containsKey(EXTRA_IMAGE_OUTPUT_FILE_NAME)) {
            base.setImageOutputFileName(extras.getString(EXTRA_IMAGE_OUTPUT_FILE_NAME));
        }
        if (extras.containsKey(EXTRA_VIDEO_OUTPUT_FILE_NAME)) {
            base.setVideoOutputFileName(extras.getString(EXTRA_VIDEO_OUTPUT_FILE_NAME));
        }
        if (extras.containsKey(EXTRA_IMAGE_OUTPUT_FILE_MIME_TYPE)) {
            base.setImageOutputFileMimeType(extras.getString(EXTRA_IMAGE_OUTPUT_FILE_MIME_TYPE));
        }
        if (extras.containsKey(EXTRA_VIDEO_OUTPUT_FILE_MIME_TYPE)) {
            base.setVideoOutputFileMimeType(extras.getString(EXTRA_VIDEO_OUTPUT_FILE_MIME_TYPE));
        }
        if (extras.containsKey(EXTRA_BUTTON_FEATURES)) {
            base.setButtonFeatures(extras.getInt(EXTRA_BUTTON_FEATURES, BUTTON_STATE_BOTH));
        }
        if (extras.containsKey(EXTRA_FACING)) {
            base.setFacing(extras.getInt(EXTRA_FACING, FACING_BACK));
        }
        if (extras.containsKey(EXTRA_SHOW_SWITCH_CAMERA)) {
            base.setShowSwitchCamera(extras.getBoolean(EXTRA_SHOW_SWITCH_CAMERA, true));
        }
        if (extras.containsKey(EXTRA_SHOW_FLASH)) {
            base.setShowFlash(extras.getBoolean(EXTRA_SHOW_FLASH, true));
        }
        return base;
    }

    private static void putExtraIfPresent(Intent intent, String key, @Nullable String value) {
        if (value != null) {
            intent.putExtra(key, value);
        }
    }
}
