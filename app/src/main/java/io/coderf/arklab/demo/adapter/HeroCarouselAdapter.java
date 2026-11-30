package io.coderf.arklab.demo.adapter;

import androidx.annotation.NonNull;

import com.bumptech.glide.Glide;

import java.util.List;

import io.coderf.arklab.common.base.BaseViewHolder;
import io.coderf.arklab.common.base.viewbinding.BaseVbRecyclerViewAdapter;
import io.coderf.arklab.demo.databinding.ItemCarouselBannerBinding;

/**
 * 轮播 Banner（ViewBinding）。
 */
public class HeroCarouselAdapter extends BaseVbRecyclerViewAdapter<String, ItemCarouselBannerBinding> {
    public HeroCarouselAdapter(List<String> list) {
        super(list);
    }

    public HeroCarouselAdapter() {
    }

    @Override
    public void onBindHolder(BaseViewHolder<ItemCarouselBannerBinding> holder, int pos) {
        Glide.with(holder.getBinding().carouselImage.getContext())
                .load(mList.get(pos))
                .into(holder.getBinding().carouselImage);
    }

}
