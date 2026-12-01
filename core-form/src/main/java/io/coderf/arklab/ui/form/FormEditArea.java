package io.coderf.arklab.ui.form;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.drawable.Drawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.constraintlayout.widget.ConstraintSet;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import io.coderf.arklab.common.utils.theme.ThemeAttrs;

import io.coderf.arklab.core.utils.DensityUtil;
import io.coderf.arklab.ui.R;
import io.coderf.arklab.ui.enums.FormTextFormatEnum;
import io.coderf.arklab.ui.enums.LabelAlignEnum;
import io.coderf.arklab.ui.enums.LabelVerticalAlignEnum;
import io.coderf.arklab.ui.impl.FormTextFormatter;


/**
 * FormEditArea 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/12/26 16:27
 */
public class FormEditArea extends FormConstraintLayout {
    /**
     * 输入框类型，默认为多行文本
     */
    protected int inputType;
    /**
     * 回车按钮样式
     */
    protected int imeOptions;
    /**
     * 格式化文本；{@link FormTextFormatEnum#NORMAL} 时不做格式化。
     */
    protected int formatText;
    /**
     * 最大输入长度，默认为-1，不限制
     */
    protected int maxLength;
    /**
     * 输入框背景
     */
    protected Drawable inputDrawable;
    /**
     * 输入框高度
     */
    protected float inputHeight;
    /**
     * 输入框内边距
     */
    protected float editAreaPadding;
    /**
     * 输入框控件引用
     */
    protected TextInputEditText editText;

    public FormEditArea(@NonNull Context context) {
        super(context);
    }

    public FormEditArea(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public FormEditArea(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void initAttr(AttributeSet attrs) {
        super.initAttr(attrs);
        TypedArray typedArray = obtainFormUi(attrs);
        try {
            inputType = resolveAndroidInputType(attrs);
            imeOptions = resolveAndroidImeOptions(attrs);
            formatText = typedArray.getInt(R.styleable.FormUI_formatText, 0);
            maxLength = typedArray.getInt(R.styleable.FormUI_maxLength, -1);
            inputDrawable = typedArray.getDrawable(R.styleable.FormUI_inputDrawable);
            inputHeight = typedArray.getDimension(R.styleable.FormUI_inputHeight, DensityUtil.dp2px(getContext(), 120f));
            editAreaPadding = typedArray.getDimension(R.styleable.FormUI_editAreaPadding, DensityUtil.dp2px(getContext(), 8f));
        } finally {
            typedArray.recycle();
        }
    }

    private int resolveAndroidInputType(@Nullable AttributeSet attrs) {
        if (attrs == null) {
            return InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE;
        }
        TypedArray a = getContext().obtainStyledAttributes(attrs, new int[]{android.R.attr.inputType});
        try {
            return a.getInt(0, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        } finally {
            a.recycle();
        }
    }

    private int resolveAndroidImeOptions(@Nullable AttributeSet attrs) {
        if (attrs == null) {
            return EditorInfo.IME_ACTION_NEXT;
        }
        TypedArray a = getContext().obtainStyledAttributes(attrs, new int[]{android.R.attr.imeOptions});
        try {
            return a.getInt(0, EditorInfo.IME_ACTION_NEXT);
        } finally {
            a.recycle();
        }
    }

    @Override
    public void createLabel() {
        super.createLabel();
        if (LabelAlignEnum.LEFT.value == labelAlign) {
            ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) tvLabel.getLayoutParams();
            params.topMargin = (int) defaultTextMargin;
        }
    }

    @Override
    public void layoutLabel() {
        if (LabelAlignEnum.TOP.value == labelAlign) {
            if (!showLabelIcon || labelIcon == null) {

                ConstraintSet constraintSet = new ConstraintSet();
                constraintSet.clone(this);
                constraintSet.connect(tvLabel.getId(), ConstraintSet.START, ConstraintSet.PARENT_ID, ConstraintSet.START);
                constraintSet.connect(tvLabel.getId(), ConstraintSet.TOP, ConstraintSet.PARENT_ID, ConstraintSet.TOP);
                constraintSet.applyTo(this);
                ConstraintLayout.LayoutParams params = (LayoutParams) tvLabel.getLayoutParams();
                params.topMargin = (int) labelTopMargin;
            } else {
                ConstraintSet constraintSet = new ConstraintSet();
                constraintSet.clone(this);
                constraintSet.connect(tvLabel.getId(), ConstraintSet.START, ivLabelIcon.getId(), ConstraintSet.END);
                constraintSet.connect(tvLabel.getId(), ConstraintSet.TOP, ConstraintSet.PARENT_ID, ConstraintSet.TOP);
                constraintSet.applyTo(this);
                ConstraintLayout.LayoutParams params = (LayoutParams) tvLabel.getLayoutParams();
                params.topMargin = (int) labelTopMargin;
            }
        } else if (LabelAlignEnum.LEFT.value == labelAlign) {
            if (!showLabelIcon || labelIcon == null) {
                ConstraintSet constraintSet = new ConstraintSet();
                constraintSet.clone(this);
                constraintSet.connect(tvLabel.getId(), ConstraintSet.START, ConstraintSet.PARENT_ID, ConstraintSet.START);
                if (LabelVerticalAlignEnum.TOP.value == labelVerticalAlign) {
                    constraintSet.connect(tvLabel.getId(), ConstraintSet.TOP, ConstraintSet.PARENT_ID, ConstraintSet.TOP, (int) labelTopMargin);
                } else if (LabelVerticalAlignEnum.CENTER.value == labelVerticalAlign) {
                    constraintSet.connect(tvLabel.getId(), ConstraintSet.BOTTOM, ConstraintSet.PARENT_ID, ConstraintSet.BOTTOM, (int) labelBottomMargin);
                    constraintSet.connect(tvLabel.getId(), ConstraintSet.TOP, ConstraintSet.PARENT_ID, ConstraintSet.TOP, (int) labelTopMargin);
                } else if (LabelVerticalAlignEnum.BOTTOM.value == labelVerticalAlign) {
                    constraintSet.connect(tvLabel.getId(), ConstraintSet.BOTTOM, ConstraintSet.PARENT_ID, ConstraintSet.BOTTOM, (int) labelBottomMargin);
                } else {
                    constraintSet.connect(tvLabel.getId(), ConstraintSet.TOP, tvSelection.getId(), ConstraintSet.TOP);
                }
                constraintSet.connect(tvLabel.getId(), ConstraintSet.END, tvRequired.getId(), ConstraintSet.START);
                constraintSet.applyTo(this);
            } else {
                ConstraintSet constraintSet = new ConstraintSet();
                constraintSet.clone(this);
                constraintSet.connect(tvLabel.getId(), ConstraintSet.START, ivLabelIcon.getId(), ConstraintSet.END);
                if (LabelVerticalAlignEnum.TOP.value == labelVerticalAlign) {
                    constraintSet.connect(tvLabel.getId(), ConstraintSet.TOP, ConstraintSet.PARENT_ID, ConstraintSet.TOP, (int) labelTopMargin);
                } else if (LabelVerticalAlignEnum.CENTER.value == labelVerticalAlign) {
                    constraintSet.connect(tvLabel.getId(), ConstraintSet.BOTTOM, ConstraintSet.PARENT_ID, ConstraintSet.BOTTOM, (int) labelBottomMargin);
                    constraintSet.connect(tvLabel.getId(), ConstraintSet.TOP, ConstraintSet.PARENT_ID, ConstraintSet.TOP, (int) labelTopMargin);
                } else if (LabelVerticalAlignEnum.BOTTOM.value == labelVerticalAlign) {
                    constraintSet.connect(tvLabel.getId(), ConstraintSet.BOTTOM, ConstraintSet.PARENT_ID, ConstraintSet.BOTTOM, (int) labelBottomMargin);
                } else {
                    constraintSet.connect(tvLabel.getId(), ConstraintSet.TOP, tvSelection.getId(), ConstraintSet.TOP);
                }
                constraintSet.connect(tvLabel.getId(), ConstraintSet.END, tvRequired.getId(), ConstraintSet.START);
                constraintSet.applyTo(this);
            }
        } else {

        }
    }

    @Override
    public void createText() {
        editText = new TextInputEditText(getContext());
        editText.setId(View.generateViewId());
        editText.setHint(hintString);
        editText.setHintTextColor(formHintTextColor != 0 ? formHintTextColor : ThemeAttrs.onSurfaceVariant(getContext()));
        editText.setBackground(null);
        if (inputDrawable != null) {
            editText.setBackground(inputDrawable);
        } else {
            editText.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        }
        editText.setEllipsize(android.text.TextUtils.TruncateAt.END);
        editText.setTextColor(formTextColor);
        editText.setTextSize(TypedValue.COMPLEX_UNIT_PX, formTextSize);
        editText.setImeOptions(imeOptions);
        editText.setInputType(inputType);
        if (maxLength > 0) {
            editText.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});
        }
        FormTextFormatter.apply(editText, FormTextFormatEnum.fromValue(formatText), -1, null);
        ConstraintLayout.LayoutParams params;
        if (LabelAlignEnum.TOP.value == labelAlign) {
            editText.setPadding((int) editAreaPadding, (int) editAreaPadding, (int) editAreaPadding, (int) editAreaPadding);
            editText.setGravity(Gravity.START | Gravity.TOP);
            params = new ConstraintLayout.LayoutParams(
                    0, LayoutParams.WRAP_CONTENT);
            params.setMarginStart((int) textEndMargin);
            params.setMarginEnd((int) textEndMargin);
            params.topMargin = (int) (defaultTextMargin / 2);
            params.bottomMargin = (int) defaultTextMargin;
        } else if (LabelAlignEnum.LEFT.value == labelAlign) {
            editText.setPadding((int) editAreaPadding, (int) editAreaPadding, (int) editAreaPadding, (int) editAreaPadding);
            editText.setGravity(Gravity.END | Gravity.TOP);
            params = new ConstraintLayout.LayoutParams(
                    0, LayoutParams.WRAP_CONTENT);
            params.setMarginStart((int) textStartMargin);
            params.setMarginEnd((int) textEndMargin);
            params.horizontalWeight = 1;
            params.topMargin = (int) defaultTextMargin;
            params.bottomMargin = (int) defaultTextMargin;
        } else {
            params = new ConstraintLayout.LayoutParams(
                    LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        }
        TextInputLayout til = FormTextInputLayouts.wrap(getContext(), editText);
        til.setId(View.generateViewId());
        if (maxLength > 0) {
            til.setCounterMaxLength(maxLength);
        }
        textInputLayout = til;
        tvSelection = til;
        addView(til, params);
        applyEditAreaChrome();
        // 与 FormEditText 一致：ViewBinding/代码读写时把输入同步到 dataSource
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                syncDataSourceFromEditable(s);
            }
        });
    }

    @Override
    protected void applyInputChrome() {
        super.applyInputChrome();
        applyEditAreaChrome();
    }

    @NonNull
    public TextInputEditText getEditText() {
        return editText;
    }

    /**
     * wrap/compact 会清掉 EditText 背景和高度；多行框要把 {@link #inputDrawable} 和 {@link #inputHeight} 补回去，
     * helper/counter 留在输入框下方，不挤占背景区域。
     */
    private void applyEditAreaChrome() {
        if (editText == null) {
            return;
        }
        int padding = (int) editAreaPadding;
        editText.setPadding(padding, padding, padding, padding);
        if (inputDrawable != null) {
            editText.setBackground(inputDrawable);
        }
        int height = (int) inputHeight;
        editText.setMinimumHeight(height);
        editText.setMinHeight(height);
        ViewGroup.LayoutParams childLp = editText.getLayoutParams();
        if (childLp != null) {
            childLp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            childLp.height = height;
            editText.setLayoutParams(childLp);
        }
        if (LabelAlignEnum.TOP.value == labelAlign) {
            editText.setGravity(Gravity.START | Gravity.TOP);
        } else {
            editText.setGravity(Gravity.END | Gravity.TOP);
        }
    }

    @Override
    public void layoutText() {
        if (LabelAlignEnum.TOP.value == labelAlign) {
            ConstraintSet constraintSet = new ConstraintSet();
            constraintSet.clone(this);
            constraintSet.connect(tvSelection.getId(), ConstraintSet.START, ConstraintSet.PARENT_ID, ConstraintSet.START);
            constraintSet.connect(tvSelection.getId(), ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END);
            constraintSet.connect(tvSelection.getId(), ConstraintSet.TOP, tvLabel.getId(), ConstraintSet.BOTTOM);
            constraintSet.connect(tvSelection.getId(), ConstraintSet.BOTTOM, ConstraintSet.PARENT_ID, ConstraintSet.BOTTOM);
            constraintSet.applyTo(this);
        } else if (LabelAlignEnum.LEFT.value == labelAlign) {
            ConstraintSet constraintSet = new ConstraintSet();
            constraintSet.clone(this);
            constraintSet.connect(tvSelection.getId(), ConstraintSet.START, tvRequired.getId(), ConstraintSet.END);
            constraintSet.connect(tvSelection.getId(), ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END);
            constraintSet.connect(tvSelection.getId(), ConstraintSet.TOP, ConstraintSet.PARENT_ID, ConstraintSet.TOP);
            constraintSet.connect(tvSelection.getId(), ConstraintSet.BOTTOM, ConstraintSet.PARENT_ID, ConstraintSet.BOTTOM);
            constraintSet.applyTo(this);
        } else {

        }
    }

    @Override
    protected void applySelectionAlignParams() {
        super.applySelectionAlignParams();
        if (editText == null || tvSelection == null) {
            return;
        }
        LayoutParams params = (LayoutParams) tvSelection.getLayoutParams();
        if (params == null) {
            return;
        }
        boolean top = LabelAlignEnum.TOP.value == labelAlign;
        params.width = 0;
        params.height = LayoutParams.WRAP_CONTENT;
        if (top) {
            params.horizontalWeight = 0;
            params.topMargin = (int) (defaultTextMargin / 2);
            params.bottomMargin = (int) defaultTextMargin;
            params.setMarginStart((int) textEndMargin);
            params.setMarginEnd((int) textEndMargin);
        } else {
            params.horizontalWeight = 1;
            params.topMargin = (int) defaultTextMargin;
            params.bottomMargin = (int) defaultTextMargin;
            params.setMarginStart((int) textStartMargin);
            params.setMarginEnd((int) textEndMargin);
        }
        applyEditAreaChrome();
        tvSelection.setLayoutParams(params);
        applySelectionSizeConstraints();
    }

    /**
     * 不要使用这个因为会导致databinding双向绑定无效
     */
    public void addTextChangedListener(TextWatcher watcher) {
        editText.addTextChangedListener(watcher);
    }

}

