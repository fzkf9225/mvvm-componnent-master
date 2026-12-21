package io.coderf.arklab.scan.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.coderf.arklab.scan.R;
import io.coderf.arklab.scan.model.QrCodeHit;
import io.coderf.arklab.common.utils.theme.ThemeAttrs;
import io.coderf.arklab.core.utils.DensityUtil;

/**
 * 多码点选遮罩：码中心主题色圆钮 + 箭头，顶部取消，底部提示。
 * 单码场景不要使用本控件。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/12/4 9:03
 * @updated 2026/12/4 14:14
 */
public class QrCodeMarkerOverlay extends View {

    public interface OnMarkerClickListener {
        void onMarkerClick(@NonNull QrCodeHit hit);
    }

    public interface OnDismissListener {
        void onDismiss();
    }

    private final Paint dimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint circleFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint circleStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arrowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrowPath = new Path();
    private final RectF cancelHitRect = new RectF();
    private final List<QrCodeHit> hits = new ArrayList<>();
    private final List<RectF> viewRects = new ArrayList<>();

    @Nullable
    private ImageView imageView;
    private int bitmapWidth;
    private int bitmapHeight;
    @Nullable
    private OnMarkerClickListener markerClickListener;
    @Nullable
    private OnDismissListener dismissListener;
    @Nullable
    private ViewTreeObserver.OnPreDrawListener preDrawListener;

    public QrCodeMarkerOverlay(Context context) {
        super(context);
        init();
    }

    public QrCodeMarkerOverlay(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public QrCodeMarkerOverlay(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setClickable(true);
        setFocusable(true);
        int onScrim = ContextCompat.getColor(getContext(), io.coderf.arklab.common.R.color.white);
        dimPaint.setStyle(Paint.Style.FILL);
        dimPaint.setColor(0xB3000000);
        circleFillPaint.setStyle(Paint.Style.FILL);
        circleStrokePaint.setStyle(Paint.Style.STROKE);
        circleStrokePaint.setStrokeWidth(DensityUtil.dp2px(getContext(), 2f));
        arrowPaint.setStyle(Paint.Style.STROKE);
        arrowPaint.setStrokeCap(Paint.Cap.ROUND);
        arrowPaint.setStrokeJoin(Paint.Join.ROUND);
        arrowPaint.setStrokeWidth(DensityUtil.dp2px(getContext(), 2.2f));
        textPaint.setColor(onScrim);
        textPaint.setTextSize(DensityUtil.sp2px(getContext(), 16f));
        setVisibility(GONE);
    }

    /**
     * 展示多码点选框。
     */
    public void showMarkers(@NonNull ImageView boundImageView,
                            @NonNull List<QrCodeHit> markerHits,
                            int imageWidth,
                            int imageHeight,
                            @Nullable OnMarkerClickListener onMarkerClick,
                            @Nullable OnDismissListener onDismiss) {
        clearInternal(false);
        this.imageView = boundImageView;
        this.hits.clear();
        this.hits.addAll(markerHits);
        this.bitmapWidth = Math.max(imageWidth, 1);
        this.bitmapHeight = Math.max(imageHeight, 1);
        this.markerClickListener = onMarkerClick;
        this.dismissListener = onDismiss;
        preDrawListener = () -> {
            remapAndInvalidate();
            return true;
        };
        boundImageView.getViewTreeObserver().addOnPreDrawListener(preDrawListener);
        setVisibility(VISIBLE);
        bringToFront();
        remapAndInvalidate();
    }

    public void clear() {
        clearInternal(true);
    }

    private void clearInternal(boolean notify) {
        if (imageView != null && preDrawListener != null) {
            imageView.getViewTreeObserver().removeOnPreDrawListener(preDrawListener);
        }
        imageView = null;
        preDrawListener = null;
        hits.clear();
        viewRects.clear();
        markerClickListener = null;
        setVisibility(GONE);
        if (notify && dismissListener != null) {
            OnDismissListener listener = dismissListener;
            dismissListener = null;
            listener.onDismiss();
        } else {
            dismissListener = null;
        }
    }

    private void remapAndInvalidate() {
        viewRects.clear();
        if (imageView == null || hits.isEmpty()) {
            invalidate();
            return;
        }
        RectF display = displayRectOf(imageView);
        if (display == null || display.width() <= 0 || display.height() <= 0) {
            invalidate();
            return;
        }
        for (QrCodeHit hit : hits) {
            RectF src = hit.getBoundsInBitmap();
            if (src == null) {
                viewRects.add(null);
                continue;
            }
            float left = display.left + src.left / bitmapWidth * display.width();
            float top = display.top + src.top / bitmapHeight * display.height();
            float right = display.left + src.right / bitmapWidth * display.width();
            float bottom = display.top + src.bottom / bitmapHeight * display.height();
            viewRects.add(new RectF(left, top, right, bottom));
        }
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (getVisibility() != VISIBLE || hits.isEmpty()) {
            return;
        }
        int themeColor = ThemeAttrs.primary(getContext());
        int onTheme = ThemeAttrs.onPrimary(getContext());
        circleFillPaint.setColor(themeColor);
        circleStrokePaint.setColor(onTheme);
        arrowPaint.setColor(onTheme);

        canvas.drawRect(0, 0, getWidth(), getHeight(), dimPaint);
        float radius = DensityUtil.dp2px(getContext(), 22f);
        for (RectF rect : viewRects) {
            if (rect == null) {
                continue;
            }
            float cx = rect.centerX();
            float cy = rect.centerY();
            canvas.drawCircle(cx, cy, radius, circleFillPaint);
            canvas.drawCircle(cx, cy, radius, circleStrokePaint);
            drawArrow(canvas, cx, cy, radius);
        }
        drawCancel(canvas);
        drawHint(canvas);
    }

    private void drawArrow(@NonNull Canvas canvas, float cx, float cy, float radius) {
        float shaft = radius * 0.42f;
        float head = radius * 0.28f;
        float left = cx - shaft * 0.45f;
        float right = cx + shaft * 0.45f;
        canvas.drawLine(left, cy, right - head * 0.15f, cy, arrowPaint);
        arrowPath.reset();
        arrowPath.moveTo(right - head, cy - head);
        arrowPath.lineTo(right, cy);
        arrowPath.lineTo(right - head, cy + head);
        canvas.drawPath(arrowPath, arrowPaint);
    }

    private void drawCancel(@NonNull Canvas canvas) {
        String cancel = getContext().getString(R.string.cancel);
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setTextSize(DensityUtil.sp2px(getContext(), 16f));
        float x = DensityUtil.dp2px(getContext(), 20f);
        float y = DensityUtil.dp2px(getContext(), 48f);
        canvas.drawText(cancel, x, y, textPaint);
        float width = textPaint.measureText(cancel);
        Paint.FontMetrics metrics = textPaint.getFontMetrics();
        float pad = DensityUtil.dp2px(getContext(), 12f);
        cancelHitRect.set(x - pad, y + metrics.ascent - pad, x + width + pad, y + metrics.descent + pad);
    }

    private void drawHint(@NonNull Canvas canvas) {
        String tip = getContext().getString(R.string.preview_qr_pick_marker_tip);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(DensityUtil.sp2px(getContext(), 15f));
        float y = getHeight() - DensityUtil.dp2px(getContext(), 72f);
        canvas.drawText(tip, getWidth() / 2f, y, textPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (getVisibility() != VISIBLE) {
            return false;
        }
        if (event.getAction() == MotionEvent.ACTION_UP) {
            float x = event.getX();
            float y = event.getY();
            if (cancelHitRect.contains(x, y)) {
                clear();
                return true;
            }
            float hitRadius = DensityUtil.dp2px(getContext(), 28f);
            for (int i = 0; i < viewRects.size(); i++) {
                RectF rect = viewRects.get(i);
                if (rect == null) {
                    continue;
                }
                float dx = x - rect.centerX();
                float dy = y - rect.centerY();
                if (dx * dx + dy * dy <= hitRadius * hitRadius) {
                    QrCodeHit hit = hits.get(i);
                    OnMarkerClickListener listener = markerClickListener;
                    // 选中不回调 dismiss，仅取消按钮触发 onDismiss
                    clearInternal(false);
                    if (listener != null) {
                        listener.onMarkerClick(hit);
                    }
                    return true;
                }
            }
            return true;
        }
        return true;
    }

    @Nullable
    private static RectF displayRectOf(@NonNull ImageView view) {
        Drawable drawable = view.getDrawable();
        if (drawable == null) {
            return null;
        }
        RectF rect = new RectF(drawable.getBounds());
        view.getImageMatrix().mapRect(rect);
        return rect;
    }

    /**
     * 从图片 View 向上查找同页 overlay。
     */
    @Nullable
    public static QrCodeMarkerOverlay findFrom(@Nullable View photoView) {
        if (photoView == null) {
            return null;
        }
        ViewParent parent = photoView.getParent();
        while (parent instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) parent;
            View overlay = group.findViewById(R.id.preview_qr_marker_overlay);
            if (overlay instanceof QrCodeMarkerOverlay) {
                return (QrCodeMarkerOverlay) overlay;
            }
            parent = group.getParent();
        }
        return null;
    }

    @NonNull
    public static List<QrCodeHit> hitsWithBounds(@NonNull List<QrCodeHit> source) {
        if (source.isEmpty()) {
            return Collections.emptyList();
        }
        List<QrCodeHit> out = new ArrayList<>();
        for (QrCodeHit hit : source) {
            if (hit.getBoundsInBitmap() != null) {
                out.add(hit);
            }
        }
        return out;
    }
}
