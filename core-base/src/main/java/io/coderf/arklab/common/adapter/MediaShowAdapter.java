package io.coderf.arklab.common.adapter;

import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

import io.coderf.arklab.common.R;
import io.coderf.arklab.common.activity.VideoPlayerActivity;
import io.coderf.arklab.common.base.BaseViewHolder;
import io.coderf.arklab.common.bean.AttachmentBean;
import io.coderf.arklab.common.databinding.AdapterMediaShowItemBinding;
import io.coderf.arklab.common.enums.AttachmentTypeEnum;
import io.coderf.arklab.common.utils.common.AttachmentUtil;
import io.coderf.arklab.common.utils.common.LivePhotoInfo;
import io.coderf.arklab.core.utils.FileUtil;
import io.coderf.arklab.common.utils.log.LogUtil;
import io.coderf.arklab.common.helper.CornerShapeHelper;

/**
 * 添加视频
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2021/4/2
 */
public class MediaShowAdapter extends BaseMediaRecyclerViewAdapter<AttachmentBean, AdapterMediaShowItemBinding> {
    public final String TAG = this.getClass().getSimpleName();

    public MediaShowAdapter() {
        super();
    }

    @Override
    public int getLayoutId() {
        return R.layout.adapter_media_show_item;
    }

    @Override
    public void onBindHolder(BaseViewHolder<AdapterMediaShowItemBinding> holder, int pos) {
        AttachmentBean item = mList.get(pos);
        AttachmentTypeEnum attachmentTypeEnum = AttachmentUtil.getMediaType(
                holder.getBinding().imageVideo.getContext(), item.getFileType(), item.getPath());
        if (AttachmentTypeEnum.VIDEO == attachmentTypeEnum) {
            holder.getBinding().mediaPlay.setVisibility(View.VISIBLE);
        } else {
            holder.getBinding().mediaPlay.setVisibility(View.GONE);
        }
        // 实况图显示 LIVE 角标（受 showLiveBadge 控制），不走视频播放钮
        if (showLiveBadge) {
            LivePhotoInfo.applyBadge(holder.getBinding().tvLiveBadge.getRoot(),
                    AttachmentTypeEnum.VIDEO == attachmentTypeEnum ? null : item);
        } else {
            holder.getBinding().tvLiveBadge.getRoot().setVisibility(View.GONE);
        }
        Glide.with(holder.getBinding().imageVideo.getContext())
                .load(getDisplayPath(item))
                .apply(new RequestOptions().placeholder(placeholderImage == null ? getPlaceholderDefaultImage() : placeholderImage)
                        .error(errorImage == null ? getErrorDefaultImage() : errorImage))
                .into(holder.getBinding().imageVideo);
    }

    @Override
    protected BaseViewHolder<AdapterMediaShowItemBinding> createViewHold(AdapterMediaShowItemBinding binding) {
        return new ViewHolder(binding, this);
    }

    private static class ViewHolder extends BaseViewHolder<AdapterMediaShowItemBinding> {
        public <T> ViewHolder(@NotNull AdapterMediaShowItemBinding binding, MediaShowAdapter adapter) {
            super(binding, adapter);
            CornerShapeHelper.apply(binding.imageVideo, adapter.radius,
                    Objects.requireNonNullElse(adapter.bgColor, Color.TRANSPARENT));
            binding.imageVideo.setOnClickListener(v -> {
                try {
                    adapter.showPreviewPhoto(v.getContext(), adapter.getList(), getAbsoluteAdapterPosition());
                } catch (Exception e) {
                    e.printStackTrace();
                    Toast.makeText(v.getContext(), "图片打开失败", Toast.LENGTH_SHORT).show();
                }
            });
            binding.mediaPlay.setOnClickListener(v -> {
                try {
                    adapter.showPreviewPhoto(v.getContext(), adapter.getList(), getAbsoluteAdapterPosition());
                } catch (Exception e) {
                    e.printStackTrace();
                    Toast.makeText(v.getContext(), "视频打开失败", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }
}
