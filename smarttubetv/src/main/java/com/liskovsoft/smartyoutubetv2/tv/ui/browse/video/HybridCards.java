package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video;

import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Outline;
import android.text.TextUtils;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.util.Pair;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.TextView;

import androidx.leanback.widget.FocusHighlight;
import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.RowPresenter;

import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.presenter.VideoCardPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview.ComplexImageCardView;

@TargetApi(21)
final class HybridCards extends VideoCardPresenter {
    static final class Rows extends ListRowPresenter {
        Rows() {
            super(FocusHighlight.ZOOM_FACTOR_XSMALL, false);
            setSelectEffectEnabled(false);
            setShadowEnabled(false);
            enableChildRoundedCorners(false);
        }

        @Override
        protected void onRowViewSelected(RowPresenter.ViewHolder holder, boolean selected) {
            super.onRowViewSelected(holder, selected);
            compact(holder);
        }

        @Override
        protected void onRowViewExpanded(RowPresenter.ViewHolder holder, boolean expanded) {
            super.onRowViewExpanded(holder, expanded);
            compact(holder);
        }

        private void compact(RowPresenter.ViewHolder holder) {
            View grid = ((ListRowPresenter.ViewHolder) holder).getGridView();
            int gap = Math.round(grid.getResources().getDisplayMetrics().density * 6);
            grid.setPadding(grid.getPaddingLeft(), gap, grid.getPaddingRight(), gap);
        }

        @Override
        protected void initializeRowViewHolder(RowPresenter.ViewHolder holder) {
            super.initializeRowViewHolder(holder);
            ListRowPresenter.ViewHolder row = (ListRowPresenter.ViewHolder) holder;
            float density = holder.view.getResources().getDisplayMetrics().density;
            row.getGridView().setHorizontalSpacing(Math.round(12 * density));
            if (row.getHeaderViewHolder() != null) {
                TextView label = row.getHeaderViewHolder().view.findViewById(R.id.row_header);
                if (label != null) {
                    label.setTextColor(Color.WHITE);
                    label.setTextSize(18);
                    label.setTypeface(Typeface.DEFAULT_BOLD);
                }
            }
        }
    }

    @Override
    protected Pair<Integer, Integer> getCardDimensPx(Context context) {
        float scale = MainUIData.instance(context).getVideoGridScale();
        int width = Math.round(232 * context.getResources().getDisplayMetrics().density * scale);
        return Pair.create(width, Math.round(width * 9f / 16));
    }

    @Override
    public Presenter.ViewHolder onCreateViewHolder(ViewGroup parent) {
        Presenter.ViewHolder holder = super.onCreateViewHolder(parent);
        View card = holder.view;
        card.setBackgroundColor(Color.TRANSPARENT);
        View info = card.findViewById(R.id.info_field);
        info.setBackgroundColor(Color.TRANSPARENT);
        info.setPaddingRelative(0, Math.round(3 * card.getResources().getDisplayMetrics().density), 0, 0);
        info.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
        // Limit the reserved space without disabling the existing focus marquee.
        ComplexImageCardView videoCard = (ComplexImageCardView) card;
        videoCard.setTitleLinesNum(1);
        videoCard.setContentLinesNum(1);
        TextView title = card.findViewById(R.id.title_text);
        TextView subtitle = card.findViewById(R.id.content_text);
        if (title != null) {
            title.setIncludeFontPadding(false);
            title.setTextColor(Color.WHITE);
            title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            title.setTextSize(14);
        }
        if (subtitle != null) {
            subtitle.setIncludeFontPadding(false);
            subtitle.setTextColor(0xffbcc2cb);
            subtitle.setTypeface(Typeface.DEFAULT);
            subtitle.setTextSize(11);
        }

        View image = card.findViewById(R.id.main_image_wrapper);
        float density = card.getResources().getDisplayMetrics().density;
        float radius = 10 * density;
        image.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        image.setClipToOutline(true);
        // Keep the focus ring above badges and previews without covering the text.
        GradientDrawable ring = new GradientDrawable();
        ring.setCornerRadius(radius);
        ring.setStroke(Math.round(2 * density), Color.WHITE);
        GradientDrawable halo = new GradientDrawable();
        halo.setCornerRadius(radius);
        halo.setStroke(Math.round(5 * density), 0x45c0e0ff);
        LayerDrawable focus = new LayerDrawable(new android.graphics.drawable.Drawable[]{halo, ring});
        image.getOverlay().add(focus);
        image.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) ->
                focus.setBounds(0, 0, r - l, b - t));
        image.setTag(R.id.main_image_wrapper, focus);
        updateCardBackgroundColor((ComplexImageCardView) card, card.isSelected());
        return holder;
    }

    @Override
    public void onBindViewHolder(Presenter.ViewHolder holder, Object item) {
        super.onBindViewHolder(holder, item);
        CharSequence detail = ((Video) item).getSecondTitle();
        if (detail != null) {
            int first = TextUtils.indexOf(detail, '•');
            int second = first < 0 ? -1 : TextUtils.indexOf(detail, '•', first + 1);
            if (second > 0) ((ComplexImageCardView) holder.view).setContentText(detail.subSequence(0, second));
        }
        TextView badge = holder.view.findViewById(R.id.extra_text_badge);
        if (badge != null && badge.getBackground() instanceof android.graphics.drawable.ColorDrawable) {
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(((android.graphics.drawable.ColorDrawable) badge.getBackground()).getColor());
            shape.setCornerRadius(4 * badge.getResources().getDisplayMetrics().density);
            badge.setBackground(shape);
        }
    }

    @Override
    protected void updateCardBackgroundColor(ComplexImageCardView card, boolean selected) {
        View image = card.findViewById(R.id.main_image_wrapper);
        LayerDrawable ring = (LayerDrawable) image.getTag(R.id.main_image_wrapper);
        if (ring != null) ring.setAlpha(selected ? 255 : 0);
    }
}
