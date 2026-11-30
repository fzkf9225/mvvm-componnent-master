package io.coderf.arklab.demo.adapter;

import androidx.annotation.NonNull;

import com.bumptech.glide.Glide;

import java.util.List;

import io.coderf.arklab.common.base.BaseViewHolder;
import io.coderf.arklab.common.base.viewbinding.BaseVbRecyclerViewAdapter;
import io.coderf.arklab.demo.databinding.ItemCarouselShelfBinding;

/**
 * 货架轮播（ViewBinding）。
 */
public class ShelfCarouselAdapter extends BaseVbRecyclerViewAdapter<String, ItemCarouselShelfBinding> {
    public ShelfCarouselAdapter() {
    }

    public ShelfCarouselAdapter(List<String> list) {
        super(list);
    }

    @Override
    public void onBindHolder(BaseViewHolder<ItemCarouselShelfBinding> holder, int pos) {
        Glide.with(holder.getBinding().carouselImage).load(mList.get(pos)).into(holder.getBinding().carouselImage);
    }

}
