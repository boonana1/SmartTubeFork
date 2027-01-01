package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video;

import android.annotation.TargetApi;
import android.text.format.DateUtils;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.service.VideoStateService;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.common.utils.ClickbaitRemover;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview.ComplexImageView;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.marqueetextviewcompat.MarqueeTextViewCompat;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.leanback.widget.Presenter;
import com.bumptech.glide.Glide;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.LongClickPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.HybridType;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** Read-only companion to the Leanback list. Never takes focus or starts playback. */
@TargetApi(21)
final class HybridPlaylist extends FrameLayout {
    private final ImageView backdrop;
    private final TextView title;
    private final TextView subtitle;
    private final LinearLayout previews;
    private final boolean library;
    private final TextView time;
    private final android.widget.ProgressBar progress;
    private final LinearLayout actions;
    private Video current;
    private Disposable request;
    private final Runnable load = this::loadSelection;

    static boolean isPlaylist(Video video) {
        return video != null && (video.itemType == MediaItem.TYPE_PLAYLIST ||
                video.hasPlaylist() || video.belongsToUserPlaylists());
    }

    private static int dp(Context context, int value) {
        return Math.round(context.getResources().getDisplayMetrics().density * value);
    }

    private static GradientDrawable shape(int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(radius);
        return bg;
    }

    private static TextView label(Context context, int size, int weight, int lines) {
        TextView text = new TextView(context);
        text.setTextColor(weight >= 600 ? Color.WHITE : 0xffc1cbd9);
        text.setTextSize(size);
        text.setMaxLines(lines);
        text.setEllipsize(TextUtils.TruncateAt.END);
        HybridType.apply(text, weight);
        return text;
    }

    private static ImageView image(Context context) {
        ImageView view = new ImageView(context);
        view.setScaleType(ImageView.ScaleType.CENTER_CROP);
        view.setBackground(shape(0xff263141, dp(context, 8)));
        view.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        view.setClipToOutline(true);
        return view;
    }

    HybridPlaylist(Context context, boolean library, VideoGroupPresenter presenter) {
        super(context);
        this.library = library;
        backdrop = image(context);
        addView(backdrop, new LayoutParams(MATCH_PARENT, dp(context, library ? 214 : 185)));
        View fade = new View(context);
        fade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x080a1018, 0x400a1018, HybridHome.SURFACE}));
        addView(fade, new LayoutParams(MATCH_PARENT, dp(context, library ? 215 : 186)));

        LinearLayout info = new LinearLayout(context);
        info.setOrientation(LinearLayout.VERTICAL);
        title = label(context, library ? 23 : 21, 700, 2);
        subtitle = label(context, 13, 400, 2);
        previews = new LinearLayout(context);
        previews.setOrientation(LinearLayout.VERTICAL);
        info.addView(title);
        info.addView(subtitle);
        time = label(context, 13, 600, 1);
        progress = new android.widget.ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        progress.setVisibility(GONE);
        info.addView(progress, MATCH_PARENT, dp(context, 14));
        info.addView(time);
        actions = new LinearLayout(context);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setPadding(0, dp(context, 10), 0, 0);
        if (!library) {
            button(context.getString(R.string.play_video), () -> presenter.onVideoItemClicked(current));
            if (MainUIData.instance(context).isMenuItemEnabled(MainUIData.MENU_ITEM_PLAY_FROM_START)) {
                button(context.getString(R.string.play_from_start), () -> {
                    VideoStateService.instance(context).save(new VideoStateService.State(current, 0));
                    PlaybackPresenter.instance(context).openVideo(current);
                });
            }
            button("•••", () -> presenter.onVideoItemLongClicked(current));
            info.addView(actions);
            // The first selection can arrive while the grid is laying out its siblings.
            // Reserve the action row on that first measure, without exposing inactive buttons.
            actions.setVisibility(INVISIBLE);
        }
        info.addView(previews);
        info.setPadding(dp(context, 6), dp(context, library ? 160 : 165), dp(context, 6), 0);
        addView(info, new LayoutParams(MATCH_PARENT, WRAP_CONTENT));
    }

    private void button(String text, Runnable click) {
        TextView action = label(getContext(), 13, 600, 1);
        action.setText(text);
        action.setGravity(Gravity.CENTER);
        action.setFocusable(true);
        action.setPadding(dp(getContext(), 9), 0, dp(getContext(), 9), 0);
        action.setBackground(shape(0x24ffffff, dp(getContext(), 20)));
        action.setOnFocusChangeListener((v, focused) -> {
            action.setTextColor(focused ? HybridHome.SURFACE : Color.WHITE);
            action.setBackground(shape(focused ? Color.WHITE : 0x24ffffff, dp(getContext(), 20)));
        });
        action.setOnClickListener(v -> {
            if (current != null) click.run();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WRAP_CONTENT, dp(getContext(), 38));
        lp.setMarginEnd(dp(getContext(), 5));
        actions.addView(action, lp);
    }

    private final Runnable reflow = () -> {
        // RecyclerView may have suppressed a requestLayout during its selection callback.
        requestLayout();
    };

    void select(Video video) {
        cancel();
        current = video;
        previews.removeAllViews();
        title.setText(video == null ? null : video.getTitle());
        subtitle.setText(video == null ? null : video.getSecondTitle());
        time.setText(null);
        progress.setVisibility(GONE);
        if (!library) {
            boolean show = video != null && video.videoId != null;
            if (show && actions.getVisibility() != VISIBLE) post(reflow);
            actions.setVisibility(show ? VISIBLE : INVISIBLE);
            if (video != null && video.videoId != null) {
                VideoStateService.State state = VideoStateService.instance(getContext()).getByVideoId(video.videoId);
                long pos = state != null ? state.positionMs : video.getPositionMs();
                long length = state != null ? state.durationMs : video.getDurationMs();
                if (length > 0 && !video.isLive) {
                    progress.setVisibility(VISIBLE);
                    progress.setProgress(Math.round(100f * Math.max(0, pos) / length));
                    time.setText(DateUtils.formatElapsedTime(Math.max(0, pos) / 1000) + "  /  " +
                            DateUtils.formatElapsedTime(length / 1000));
                }
            }
        }
        if (video == null) {
            Glide.with(getContext()).clear(backdrop);
            backdrop.setImageDrawable(null);
        } else {
            postDelayed(load, 260);
        }
    }

    private static com.bumptech.glide.RequestBuilder<android.graphics.drawable.Drawable> coverRequest(
            Context context, Video video) {
        com.bumptech.glide.RequestManager images = Glide.with(context);
        String url = ClickbaitRemover.updateThumbnail(video, MainUIData.instance(context).getThumbQuality());
        // Pinned items may contain stale custom thumbnails. Try the original, then the standard video cover.
        String fallback = video.cardImageUrl;
        if (video.videoId != null && video.videoId.matches("[a-zA-Z0-9_-]{11}")) {
            fallback = "https://i.ytimg.com/vi/" + video.videoId + "/hqdefault.jpg";
        }
        com.bumptech.glide.RequestBuilder<android.graphics.drawable.Drawable> backup =
                images.load(fallback).disallowHardwareConfig().error(R.drawable.card_placeholder);
        if (!TextUtils.isEmpty(video.cardImageUrl) && !TextUtils.equals(url, video.cardImageUrl)) {
            backup = images.load(video.cardImageUrl).disallowHardwareConfig().error(backup);
        }
        return images.load(url).disallowHardwareConfig().error(backup);
    }

    private void loadSelection() {
        Video selected = current;
        if (selected == null || !isAttachedToWindow()) return;
        com.bumptech.glide.RequestBuilder<android.graphics.drawable.Drawable> cover = coverRequest(getContext(), selected);
        if (!TextUtils.isEmpty(selected.bgImageUrl)) {
            cover = Glide.with(getContext()).load(selected.bgImageUrl).disallowHardwareConfig().error(cover);
        }
        cover.override(960, 540).into(backdrop);
        if (!library || selected.mediaItem == null) return;

        // A separate subscription avoids cancelling the foreground presenter's pagination.
        request = YouTubeServiceManager.instance().getContentService().getGroupObserve(selected.mediaItem)
                .subscribeOn(Schedulers.io()).take(1).observeOn(AndroidSchedulers.mainThread())
                .subscribe(group -> {
                    if (current != selected || group.getMediaItems() == null) return;
                    for (MediaItem item : group.getMediaItems()) {
                        if (item == null) continue;
                        Video video = Video.from(item);
                        if (video == null) continue;
                        Row row = new Row(getContext(), true, false);
                        row.bind(video);
                        previews.addView(row, MATCH_PARENT, dp(getContext(), 61));
                        if (previews.getChildCount() == 3) break;
                    }
                }, error -> { /* The local cover and title remain available offline. */ });
    }

    void cancel() {
        removeCallbacks(reflow);
        removeCallbacks(load);
        if (request != null) request.dispose();
        request = null;
    }

    @Override protected void onDetachedFromWindow() {
        cancel();
        super.onDetachedFromWindow();
    }

    static final class Rows extends LongClickPresenter {
        private final boolean library;

        Rows(boolean library) {
            this.library = library;
        }

        @Override public Presenter.ViewHolder onCreateViewHolder(ViewGroup parent) {
            Row row = new Row(parent.getContext(), library, true);
            row.setLayoutParams(new ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
            row.setFocusable(true);
            row.setClickable(true);
            return new Presenter.ViewHolder(row);
        }

        @Override public void onBindViewHolder(Presenter.ViewHolder holder, Object item) {
            super.onBindViewHolder(holder, item);
            ((Row) holder.view).bind((Video) item);
        }

        @Override public void onUnbindViewHolder(Presenter.ViewHolder holder) {
            super.onUnbindViewHolder(holder);
            Row row = (Row) holder.view;
            row.cover.stopPlayback(true);
            Glide.with(row.getContext().getApplicationContext()).clear(row.thumb);
        }
    }

    private static final class Row extends LinearLayout {
        final ImageView thumb;
        final TextView name;
        final TextView meta;

        final ComplexImageView cover;
        final MainUIData settings;
        final boolean interactive;

        Row(Context context, boolean compact, boolean interactive) {
            super(context);
            setGravity(Gravity.CENTER_VERTICAL);
            setPaddingRelative(dp(context, 8), 0, dp(context, 9), 0);
            settings = MainUIData.instance(context);
            this.interactive = interactive;
            int width = dp(context, Math.round((compact ? 78 : 120) * (interactive ? settings.getVideoGridScale() : 1)));
            int height = Math.round(width * 9f / 16);
            setMinimumHeight(height + dp(context, 16));
            cover = new ComplexImageView(context);
            cover.setMainImageDimensions(width, height);
            cover.setBackground(shape(0xff263141, dp(context, 7)));
            cover.setClipToOutline(true);
            thumb = cover.findViewById(R.id.main_image);
            thumb.getLayoutParams().width = width;
            thumb.getLayoutParams().height = height;
            addView(cover, width, height);
            LinearLayout lines = new LinearLayout(context);
            lines.setOrientation(VERTICAL);
            lines.setPaddingRelative(dp(context, 11), 0, 0, 0);
            name = field(context, 14, settings.isCardMultilineTitleEnabled());
            meta = field(context, 12, settings.isCardMultilineSubtitleEnabled());
            lines.addView(name);
            lines.addView(meta);
            addView(lines, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1));
        }

        private TextView field(Context context, int size, boolean multi) {
            if (!interactive || multi || !settings.isCardTextAutoScrollEnabled())
                return label(context, size, size == 14 ? 600 : 400, multi && interactive ? 2 : 1);
            MarqueeTextViewCompat field = new MarqueeTextViewCompat(context);
            field.setTextSize(size);
            field.setMaxLines(1);
            field.setMarqueeSpeedFactor(settings.getCardTextScrollSpeed());
            HybridType.apply(field, size == 14 ? 600 : 400);
            return field;
        }

        void bind(Video video) {
            name.setText(video.getTitle());
            meta.setText(TextUtils.isEmpty(video.badge) ? video.getSecondTitle() :
                    TextUtils.isEmpty(video.getAuthor()) ? video.badge : video.getAuthor() + "  ·  " + video.badge);
            cover.setProgress(Math.round(video.percentWatched));
            if (interactive && settings.getCardPreviewType() != MainUIData.CARD_PREVIEW_DISABLED) {
                cover.setPreview(video);
                cover.setMute(settings.getCardPreviewType() == MainUIData.CARD_PREVIEW_MUTED);
            }
            coverRequest(getContext(), video).into(thumb);
            resetScrolling(isFocused());
            style();
        }

        private final Runnable scroll = this::startScrolling;

        private void startScrolling() {
            if (!isFocused()) return;
            if (name instanceof MarqueeTextViewCompat) name.setSelected(true);
            if (meta instanceof MarqueeTextViewCompat) meta.setSelected(true);
        }

        private void resetScrolling(boolean focused) {
            removeCallbacks(scroll);
            name.setSelected(false);
            meta.setSelected(false);
            if (focused && settings.isCardTextAutoScrollEnabled()) postDelayed(scroll, 2_000);
        }

        @Override protected void onDetachedFromWindow() {
            resetScrolling(false);
            cover.stopPlayback(true);
            super.onDetachedFromWindow();
        }

        @Override protected void onFocusChanged(boolean focused, int direction, android.graphics.Rect previous) {
            super.onFocusChanged(focused, direction, previous);
            resetScrolling(focused);
            if (focused && settings.getCardPreviewType() != MainUIData.CARD_PREVIEW_DISABLED) cover.startPlayback();
            else cover.stopPlayback(true);
            style();
        }

        private void style() {
            setBackground(shape(isFocused() ? Color.WHITE : isFocusable() ? 0x12ffffff : 0, dp(getContext(), 12)));
            name.setTextColor(isFocused() ? HybridHome.SURFACE : Color.WHITE);
            meta.setTextColor(isFocused() ? 0xff434d59 : 0xffbcc7d6);
        }
    }
}
