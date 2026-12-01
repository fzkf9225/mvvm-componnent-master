package io.coderf.arklab.common.adapter;

import android.graphics.Color;
import android.view.View;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

import io.coderf.arklab.common.R;
import io.coderf.arklab.common.base.BaseViewHolder;
import io.coderf.arklab.common.bean.AttachmentBean;
import io.coderf.arklab.common.databinding.AdapterImageShowItemBinding;
import io.coderf.arklab.common.helper.CornerShapeHelper;
import io.coderf.arklab.common.utils.common.LivePhotoInfo;

/**
 * 展示图片适配器
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2025/10/20
 */
public class ImageShowAdapter extends BaseMediaRecyclerViewAdapter<AttachmentBean, AdapterImageShowItemBinding> {

    public ImageShowAdapter() {
        super();
    }

    @Override
    protected int getLayoutId() {
        return R.layout.adapter_image_show_item;
    }

    @Override
    public void onBindHolder(BaseViewHolder<AdapterImageShowItemBinding> holder, int pos) {
        AttachmentBean item = mList.get(pos);
        if (showLiveBadge) {
            LivePhotoInfo.applyBadge(holder.getBinding().tvLiveBadge.getRoot(), item);
        } else {
            holder.getBinding().tvLiveBadge.getRoot().setVisibility(View.GONE);
        }
        Glide.with(holder.getBinding().cornerImage.getContext())
                .load(getDisplayPath(item))
                .apply(new RequestOptions().placeholder(placeholderImage == null ? getPlaceholderDefaultImage() : placeholderImage)
                        .error(errorImage == null ? getErrorDefaultImage() : errorImage))
                .into(holder.getBinding().cornerImage);
    }

    @Override
    protected BaseViewHolder<AdapterImageShowItemBinding> createViewHold(AdapterImageShowItemBinding binding) {
        return new ViewHolder(binding, this);
    }

    private static class ViewHolder extends BaseViewHolder<AdapterImageShowItemBinding> {

        public <T> ViewHolder(@NotNull AdapterImageShowItemBinding binding, ImageShowAdapter adapter) {
            super(binding, adapter);
            CornerShapeHelper.apply(binding.cornerImage, adapter.radius,
                    Objects.requireNonNullElse(adapter.bgColor, Color.TRANSPARENT));
            binding.cornerImage.setOnClickListener(v -> {
                try {
                    adapter.showPreviewPhoto(v.getContext(), adapter.getList(), getAbsoluteAdapterPosition());
                } catch (Exception e) {
                    e.printStackTrace();
                    Toast.makeText(v.getContext(), "图片打开失败", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }
}
