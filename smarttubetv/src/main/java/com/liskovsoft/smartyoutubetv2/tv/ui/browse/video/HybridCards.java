package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video;

import android.annotation.TargetApi;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFragment;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Outline;
import android.text.TextUtils;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import androidx.recyclerview.widget.RecyclerView;
import androidx.leanback.widget.RowHeaderPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.HybridType;
import android.graphics.drawable.GradientDrawable;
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
public final class HybridCards extends VideoCardPresenter {
    private final int gridWidth;
    private final boolean shorts;
    private final boolean search;

    public static HybridCards forShorts(androidx.fragment.app.Fragment parent) {
        return new HybridCards(parent, 0, true);
    }

    private final BrowseFragment owner;

    public HybridCards(androidx.fragment.app.Fragment parent, int gridWidth) {
        this(parent, gridWidth, false);
    }

    private HybridCards(androidx.fragment.app.Fragment parent, int gridWidth, boolean shorts) {
        this.shorts = shorts;
        search = parent instanceof com.liskovsoft.smartyoutubetv2.common.app.views.SearchView;
        owner = parent instanceof BrowseFragment ? (BrowseFragment) parent : null;
        this.gridWidth = gridWidth;
    }

    @Override
    protected void onThumbnailReady() {
        if (owner != null) owner.scheduleGlassRefresh();
    }

    // Draw only around the focused thumbnail, outside its rounded clip.
    static final class Glow extends RecyclerView.ItemDecoration {
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF bounds = new RectF();

        @Override
        public void onDrawOver(Canvas canvas, RecyclerView parent, RecyclerView.State state) {
            View card = parent.getFocusedChild();
            if (card == null) return;
            View image = card.findViewById(R.id.main_image_wrapper);
            if (image == null) return;
            float dp = parent.getResources().getDisplayMetrics().density;
            int save = canvas.save();
            canvas.translate(card.getLeft() - parent.getScrollX(), card.getTop() - parent.getScrollY());
            canvas.concat(card.getMatrix());
            canvas.translate(image.getX(), image.getY());
            bounds.set(0, 0, image.getWidth(), image.getHeight());
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setColor(0xffc0e0ff);
            stroke.setStrokeWidth(dp);
            for (int i = 1; i <= 5; i++) {
                bounds.inset(-dp, -dp);
                stroke.setAlpha(7 * (6 - i));
                float radius = (10 + i) * dp;
                canvas.drawRoundRect(bounds, radius, radius, stroke);
            }
            canvas.restoreToCount(save);
        }
    }

    public static final class Rows extends ListRowPresenter {
        public Rows() {
            super(FocusHighlight.ZOOM_FACTOR_XSMALL, false);
            setHeaderPresenter(new RowHeaderPresenter() {
                @Override
                protected void onSelectLevelChanged(RowHeaderPresenter.ViewHolder holder) {
                    holder.view.setAlpha(1f);
                }
            });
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
            row.getGridView().addItemDecoration(new Glow());
            row.getGridView().setHorizontalSpacing(Math.round(12 * density));
            if (row.getHeaderViewHolder() != null) {
                TextView label = row.getHeaderViewHolder().view.findViewById(R.id.row_header);
                if (label != null) {
                    label.setTextColor(Color.WHITE);
                    label.setTextSize(18);
                    HybridType.apply(label, 700);
                }
            }
        }
    }

    @Override
    protected com.bumptech.glide.request.RequestOptions cardImageOptions() {
        return super.cardImageOptions().disallowHardwareConfig();
    }

    @Override
    protected Pair<Integer, Integer> getCardDimensPx(Context context) {
        // Preserve the original search grid dimensions and the user's card scale.
        if (search && !shorts) return super.getCardDimensPx(context);
        float scale = MainUIData.instance(context).getVideoGridScale();
        if (shorts) return GridFragmentHelper.getCardDimensPx(context,
                R.dimen.shorts_card_width, R.dimen.shorts_card_height, scale);
        int width = gridWidth > 0 ? gridWidth : Math.round(232 * context.getResources().getDisplayMetrics().density * scale);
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
        videoCard.setTextScrollDelay(2_000);
        if (owner != null) {
            videoCard.setTitleLinesNum(1);
            videoCard.setContentLinesNum(1);
        }
        TextView title = card.findViewById(R.id.title_text);
        TextView subtitle = card.findViewById(R.id.content_text);
        if (title != null) {
            title.setIncludeFontPadding(false);
            title.setTextColor(Color.WHITE);
            HybridType.apply(title, 600);
            title.setTextSize(14);
        }
        if (subtitle != null) {
            subtitle.setIncludeFontPadding(false);
            subtitle.setTextColor(0xffbcc2cb);
            HybridType.apply(subtitle, 400);
            subtitle.setTextSize(11);
        }

        View image = card.findViewById(R.id.main_image_wrapper);
        float density = card.getResources().getDisplayMetrics().density;
        boolean round = owner != null || gridWidth > 0 || MainUIData.instance(card.getContext())
                .isUiTweakEnabled(MainUIData.UI_TWEAK_ROUNDED_CORNERS);
        float radius = round ? 10 * density : 0;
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
        image.getOverlay().add(ring);
        image.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) ->
                ring.setBounds(0, 0, r - l, b - t));
        image.setTag(R.id.main_image_wrapper, ring);
        updateCardBackgroundColor((ComplexImageCardView) card, card.isSelected());
        return holder;
    }

    @Override
    public void onBindViewHolder(Presenter.ViewHolder holder, Object item) {
        super.onBindViewHolder(holder, item);
        CharSequence detail = ((Video) item).getSecondTitle();
        if (owner != null && detail != null) {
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
            int pad = Math.round(2 * badge.getResources().getDisplayMetrics().density);
            badge.setPadding(2 * pad, pad, 2 * pad, pad);
            badge.setTextSize(12);
            badge.setTextColor(Color.WHITE);
            HybridType.apply(badge, 500);
        }
    }

    @Override
    protected void updateCardBackgroundColor(ComplexImageCardView card, boolean selected) {
        View image = card.findViewById(R.id.main_image_wrapper);
        GradientDrawable ring = (GradientDrawable) image.getTag(R.id.main_image_wrapper);
        if (ring != null) ring.setAlpha(selected ? 255 : 0);
    }
}
