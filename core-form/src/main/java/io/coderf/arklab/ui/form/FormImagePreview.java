package io.coderf.arklab.ui.form;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.TypedArray;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.material.textview.MaterialTextView;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.constraintlayout.widget.ConstraintSet;
import androidx.core.content.ContextCompat;

import java.util.List;

import io.coderf.arklab.common.adapter.BaseMediaRecyclerViewAdapter;
import io.coderf.arklab.common.adapter.ImageShowAdapter;
import io.coderf.arklab.common.base.BaseRecyclerViewAdapter;
import io.coderf.arklab.common.bean.AttachmentBean;
import io.coderf.arklab.common.utils.common.AttachmentUtil;
import io.coderf.arklab.core.utils.CollectionUtil;
import io.coderf.arklab.core.utils.DensityUtil;
import io.coderf.arklab.ui.R;
import io.coderf.arklab.common.utils.theme.ThemeAttrs;

/**
 * FormImagePreview 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/12/26 16:27
 */
public class FormImagePreview extends FormMedia {
    /**
     * 适配器你
     */
    protected BaseRecyclerViewAdapter<?, ?> adapter;

    /**
     * 暂无数据控件
     */
    protected MaterialTextView tvEmpty;

    /**
     * 暂无数据控件文字颜色
     */
    protected int emptyTextColor;
    /**
     * 暂无数据控件文字大小
     */
    protected float emptyTextSize;
    /**
     * 暂无数据控件文字内容
     */
    protected String emptyText;

    public FormImagePreview(@NonNull Context context) {
        super(context);
    }

    public FormImagePreview(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public FormImagePreview(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void initAttr(AttributeSet attrs) {
        super.initAttr(attrs);
        if (attrs != null) {
            TypedArray typedArray = getContext().obtainStyledAttributes(attrs, R.styleable.FormUI);
            emptyTextColor = typedArray.getColor(R.styleable.FormUI_emptyTextColor, ThemeAttrs.onSurfaceVariant(getContext()));
            emptyTextSize = typedArray.getDimension(R.styleable.FormUI_emptyTextSize, DensityUtil.sp2px(getContext(), 14));
            emptyText = typedArray.getString(R.styleable.FormUI_emptyText);
            if (TextUtils.isEmpty(emptyText)) {
                emptyText = "暂无附件";
            }
        } else {
            emptyTextColor = ThemeAttrs.onSurfaceVariant(getContext());
            emptyTextSize = DensityUtil.sp2px(getContext(), 14);
            emptyText = "暂无附件";
        }
    }

    @Override
    protected void init() {
        super.init();
        createEmptyLayout();
        layoutEmptyLayout();
        mediaRecyclerView.setVisibility(View.GONE);
        if (adapter == null) {
            adapter = new ImageShowAdapter();
            ((ImageShowAdapter) adapter).setRadius(radius);
            ((ImageShowAdapter) adapter).setBgColor(itemBgColor);
            ((ImageShowAdapter) adapter).setErrorImage(errorImage);
            ((ImageShowAdapter) adapter).setPlaceholderImage(placeholderImage);
            applyPreviewPhotoConfigure((BaseMediaRecyclerViewAdapter<?, ?>) adapter);
        }
        mediaRecyclerView.setAdapter(adapter);
    }

    @Override
    public String[] defaultFileType() {
        return new String[]{"*/*"};
    }

    public MaterialTextView getTvEmpty() {
        return tvEmpty;
    }

    public void createEmptyLayout() {
        tvEmpty = new MaterialTextView(getContext());
        tvEmpty.setId(View.generateViewId());
        tvEmpty.setTextColor(emptyTextColor);
        tvEmpty.setTextSize(TypedValue.COMPLEX_UNIT_PX, emptyTextSize);
        tvEmpty.setText(emptyText);
        tvEmpty.setGravity(Gravity.CENTER);
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(0, DensityUtil.dp2px(getContext(), 60f));
        params.setMarginStart((int) textEndMargin);
        params.setMarginEnd((int) textEndMargin);
        params.topMargin = (int) defaultTextMargin;
        params.bottomMargin = (int) defaultTextMargin;
        addView(tvEmpty, params);
    }

    public void layoutEmptyLayout() {
        ConstraintSet constraintSet = new ConstraintSet();
        constraintSet.clone(this);
        constraintSet.connect(tvEmpty.getId(), ConstraintSet.START, ConstraintSet.PARENT_ID, ConstraintSet.START);
        constraintSet.connect(tvEmpty.getId(), ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END);
        constraintSet.connect(tvEmpty.getId(), ConstraintSet.TOP, tvLabel.getId(), ConstraintSet.BOTTOM);
        constraintSet.connect(tvEmpty.getId(), ConstraintSet.BOTTOM, ConstraintSet.PARENT_ID, ConstraintSet.BOTTOM);
        constraintSet.applyTo(this);
    }

    public <AD extends BaseRecyclerViewAdapter<?, ?>> void setAdapter(AD adapter) {
        this.adapter = adapter;
        if (adapter instanceof BaseMediaRecyclerViewAdapter<?, ?> mediaAdapter) {
            applyPreviewPhotoConfigure(mediaAdapter);
        }
        mediaRecyclerView.setAdapter(adapter);
    }

    @Override
    protected void bindPreviewPhotoConfigure() {
        if (adapter instanceof BaseMediaRecyclerViewAdapter<?, ?> mediaAdapter) {
            applyPreviewPhotoConfigure(mediaAdapter);
        }
    }

    public BaseRecyclerViewAdapter<?, ?> getAdapter() {
        return adapter;
    }

    @Override
    protected int getValidationItemCount() {
        return adapter == null ? 0 : adapter.getItemCount();
    }

    @SuppressLint("NotifyDataSetChanged")
    public <T extends AttachmentBean> void setImages(List<T> images) {
        if (adapter instanceof ImageShowAdapter imageShowAdapter) {
            List<AttachmentBean> list = (List<AttachmentBean>) images;
            imageShowAdapter.setList(list);
            imageShowAdapter.notifyDataSetChanged();
            mediaRecyclerView.setVisibility((CollectionUtil.isEmpty(images)) ? View.GONE : View.VISIBLE);
            tvEmpty.setVisibility((CollectionUtil.isEmpty(images)) ? View.VISIBLE : View.GONE);
            AttachmentUtil.enrichLiveInfoAsync(getContext(), list,
                    imageShowAdapter::notifyDataSetChanged);
        }
    }


}

