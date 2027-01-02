package com.liskovsoft.smartyoutubetv2.tv.ui.dialogs;

import android.annotation.TargetApi;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.recyclerview.widget.RecyclerView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.channel.ChannelFragment;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.SearchTagsFragment;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.VideoMenuPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.HybridGlass;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.HybridType;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.settings.HybridSettingRow;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.settings.HybridSettingsPanel;

/** Keep the original preferences and back stack. Share the sheet across browse actions. */
@TargetApi(21)
final class HybridVideoMenu {
    private final View host;
    private final View dock;
    // Fragment transitions may attach the next sheet before destroying the previous one.
    // Keep the original dock state until the last sheet leaves.
    private static final class Backdrop {
        HybridGlass.Sheet glass;
        final Drawable background;
        final Drawable dockBackground;
        final float elevation;
        final int width;
        final java.util.List<HybridVideoMenu> sheets = new java.util.ArrayList<>();

        Backdrop(View host, View dock) {
            background = host.getBackground();
            dockBackground = dock.getBackground();
            elevation = dock.getElevation();
            width = dock.getLayoutParams().width;
        }
    }

    private final Backdrop backdrop;
    private final float density;
    private final boolean settingsPane;

    HybridVideoMenu(View parent, View root, boolean videoDetails) {
        this(parent, root, videoDetails, false);
    }

    HybridVideoMenu(View parent, View root, boolean videoDetails, boolean settingsPane) {
        host = parent;
        dock = parent.findViewById(R.id.settings_preference_fragment_container);
        Object active = host.getTag(R.id.settings_preference_fragment_container);
        backdrop = active instanceof Backdrop ? (Backdrop) active : new Backdrop(host, dock);
        host.setTag(R.id.settings_preference_fragment_container, backdrop);
        this.settingsPane = settingsPane;
        backdrop.sheets.add(this);
        density = root.getResources().getDisplayMetrics().density;
        applyDock();
        // Leanback delegates to its own outline provider whenever this dock has children.
        dock.setElevation(0f);
        dock.setBackground(null);
        // The native dock already occupies 360dp on a 960dp-wide TV.
        ViewGroup.MarginLayoutParams lp = root.getLayoutParams() instanceof ViewGroup.MarginLayoutParams
                ? (ViewGroup.MarginLayoutParams) root.getLayoutParams()
                : new android.widget.FrameLayout.LayoutParams(-1, -1);
        TextView heading = root.findViewById(R.id.decor_title);
        boolean speed = !settingsPane && AppDialogPresenter.instance(root.getContext()).isFromPlayback()
                && heading != null && TextUtils.equals(heading.getText(), root.getContext().getText(R.string.video_speed));
        View messages = root.findViewById(R.id.messagesList);
        boolean left = messages != null && com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData
                .instance(root.getContext()).isCommentsPlacedLeft();
        if (settingsPane) {
            if (root.getLayoutParams() != lp) root.setLayoutParams(lp);
            HybridSettingsPanel.layout(root, true);
        } else {
            // Keep the native dialog dock and the player's fit-to-dialog behaviour.
            // A smaller inset list scrolls through all configured speed options.
            int vertical = speed ? Math.min(dp(82), root.getResources().getDisplayMetrics().heightPixels / 7) : dp(14);
            lp.setMargins(left ? dp(14) : speed ? dp(86) : 0, vertical, left ? 0 : dp(14), vertical);
            root.setLayoutParams(lp);
            if (backdrop.glass == null) {
                backdrop.glass = new HybridGlass.Sheet(backdropSource(root), 0.375f);
                if (AppDialogPresenter.instance(root.getContext()).isFromPlayback()) {
                    backdrop.glass.loadVideo(host, left);
                }
            }
            backdrop.glass.apply(root);
            root.setPadding(dp(10), dp(12), dp(10), dp(12));
        }
        if (messages instanceof RecyclerView) {
            messages.setBackground(null);
            messages.setPadding(0, dp(6), dp(6), dp(6));
            styleRows((RecyclerView) messages);
        }
        View list = root.findViewById(R.id.list);
        if (!(list instanceof RecyclerView)) list = root.findViewById(android.R.id.list);
        if (list != null) {
            list.setBackground(null);
            if (list instanceof RecyclerView) {
                styleRows((RecyclerView) list);
                if (settingsPane && list instanceof androidx.leanback.widget.VerticalGridView) {
                    ((androidx.leanback.widget.VerticalGridView) list).setVerticalSpacing(0);
                }
            }
            list.setPadding(0, 0, 0, 0);
        }
        View titleBar = root.findViewById(R.id.decor_title_container);
        if (titleBar != null) {
            titleBar.setElevation(0);
            titleBar.setBackground(null);
        }
        TextView title = heading;
        if (settingsPane) {
            if (title != null) HybridSettingsPanel.heading(title);
            // The matching panel is already visible behind this window. Only focus should change.
            return;
        }
        if (title != null) {
            title.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
            if (title.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) title.getLayoutParams();
                params.setMarginStart(dp(10));
                params.setMarginEnd(dp(10));
                params.topMargin = dp(3);
            }
            title.setTextSize(speed ? 17 : 20);
            title.setTextColor(Color.WHITE);
            title.setMaxLines(2);
            HybridType.apply(title, 700);
        }
        if (root instanceof LinearLayout && titleBar != null) {
            LinearLayout panel = (LinearLayout) root;
            int index = panel.indexOfChild(titleBar) + 1;
            Video video = videoDetails ? VideoMenuPresenter.sVideoHolder.get() : null;
            if (video != null) {
                String author = video.getAuthor();
                String info = TextUtils.isEmpty(author) ? video.badge :
                        TextUtils.isEmpty(video.badge) ? author : author + " · " + video.badge;
                if (!TextUtils.isEmpty(info)) {
                    TextView detail = new TextView(root.getContext());
                    detail.setText(info);
                    detail.setSingleLine();
                    detail.setEllipsize(TextUtils.TruncateAt.END);
                    detail.setTextColor(0xffcbd1da);
                    detail.setTextSize(13);
                    detail.setPaddingRelative(dp(10), dp(3), dp(10), 0);
                    HybridType.apply(detail, 400);
                    panel.addView(detail, index++, new LinearLayout.LayoutParams(-1, -2));
                }
            }
            View rule = new View(root.getContext());
            rule.setBackgroundColor(0x55ffffff);
            LinearLayout.LayoutParams line = new LinearLayout.LayoutParams(-1, 1);
            line.setMargins(dp(10), dp(10), dp(10), dp(10));
            panel.addView(rule, index, line);
        }
        root.setTranslationX(dp(left ? -28 : 28));
        root.setAlpha(0f);
        root.animate().alpha(1f).translationX(0).setDuration(185)
                .setInterpolator(new android.view.animation.DecelerateInterpolator(2f)).start();
    }

    private int dp(int value) {
        return Math.round(density * value);
    }

    private void applyDock() {
        host.setBackgroundColor(settingsPane ? Color.TRANSPARENT : 0x79000000);
        int screen = host.getResources().getDisplayMetrics().widthPixels;
        dock.getLayoutParams().width = settingsPane ? screen - HybridSettingsPanel.start(host) : backdrop.width;
        dock.requestLayout();
    }

    void restore() {
        if (!backdrop.sheets.remove(this)) return;
        if (!backdrop.sheets.isEmpty()) {
            backdrop.sheets.get(backdrop.sheets.size() - 1).applyDock();
            return;
        }
        if (backdrop.glass != null) backdrop.glass.release();
        host.setTag(R.id.settings_preference_fragment_container, null);
        host.setBackground(backdrop.background);
        dock.setBackground(backdrop.dockBackground);
        dock.setElevation(backdrop.elevation);
        dock.getLayoutParams().width = backdrop.width;
        dock.requestLayout();
    }

    private static View backdropSource(View root) {
        AppDialogPresenter dialog = AppDialogPresenter.instance(root.getContext());
        // Do not sample a paused browse page behind a different activity.
        if (dialog.isFromPlayback()) return null;
        View page = null;
        if (dialog.isFromChannel()) {
            Object channel = ChannelPresenter.instance(root.getContext()).getView();
            if (channel instanceof ChannelFragment) page = ((ChannelFragment) channel).getView();
        } else if (dialog.isFromSearch()) {
            Object search = SearchPresenter.currentView();
            if (search instanceof SearchTagsFragment) page = ((SearchTagsFragment) search).getView();
        } else {
            Object browse = BrowsePresenter.instance(root.getContext()).getView();
            if (browse instanceof BrowseFragment) page = ((BrowseFragment) browse).getView();
        }
        return page != null && page.isShown() && page.getWindowVisibility() == View.VISIBLE ? page : null;
    }

    private static void styleRows(RecyclerView choices) {
        for (int i = 0; i < choices.getChildCount(); i++) styleRow(choices.getChildAt(i));
        choices.addOnChildAttachStateChangeListener(new RecyclerView.OnChildAttachStateChangeListener() {
            @Override
            public void onChildViewAttachedToWindow(View row) {
                styleRow(row);
            }

            @Override
            public void onChildViewDetachedFromWindow(View row) {}
        });
    }

    private static void styleRow(View row) {
        TextView message = row.findViewById(R.id.messageText);
        if (message != null) {
            HybridType.apply(message, 400);
            message.setLineSpacing(0, 1.12f);
            // ChatKit owns the focus listener and click/long-click behaviour.
            return;
        }
        TextView title = row.findViewById(android.R.id.title);
        if (title != null) {
            if (row instanceof HybridSettingRow) HybridSettingsPanel.styleRow(row);
            title.setTextSize(15);
            bindLabel(row, title);
        }
    }

    private static ColorStateList actionColors() {
        return new ColorStateList(new int[][]{{android.R.attr.state_focused}, new int[0]},
                new int[]{0xff11151b, Color.WHITE});
    }

    private static void bindLabel(View row, TextView label) {
        boolean block = TextUtils.equals(label.getText(), row.getContext().getText(R.string.dialog_block_channel));
        int[] focus = {android.R.attr.state_focused};

        GradientDrawable active = new GradientDrawable();
        active.setColor(0xfffafaf9);
        active.setCornerRadius(10 * row.getResources().getDisplayMetrics().density);
        StateListDrawable background = new StateListDrawable();
        background.addState(focus, active);
        row.setBackground(background);
        if (android.os.Build.VERSION.SDK_INT >= 23) row.setForeground(null);
        View button = row.findViewById(R.id.button);
        View checkbox = row.findViewById(android.R.id.checkbox);
        TextView summary = row.findViewById(android.R.id.summary);
        View.OnFocusChangeListener focusStyle = (v, focused) -> {
            int color = block ? (focused ? 0xff862819 : 0xffffb6ac) : (focused ? 0xff11151b : Color.WHITE);
            label.setTextColor(color);
            HybridType.apply(label, focused && summary == null ? 700 : 500);
            if (summary != null) summary.setTextColor(focused ? 0xff374353 : 0xffa4c6ea);
            if (checkbox instanceof android.widget.CompoundButton) {
                ((android.widget.CompoundButton) checkbox).setButtonTintList(ColorStateList.valueOf(color));
            }
            if (button instanceof android.widget.CompoundButton) {
                ((android.widget.CompoundButton) button).setButtonTintList(ColorStateList.valueOf(color));
            }
        };
        focusStyle.onFocusChange(row, row.isFocused());
        row.setOnFocusChangeListener(focusStyle);
    }

    static void bind(View row) {
        TextView label = row.findViewById(android.R.id.title);
        bindLabel(row, label);
        ImageView icon = row.findViewById(android.R.id.icon);
        boolean block = TextUtils.equals(label.getText(), row.getContext().getText(R.string.dialog_block_channel));
        icon.setImageTintList(block ? new ColorStateList(
                new int[][]{{android.R.attr.state_focused}, new int[0]}, new int[]{0xff862819, 0xffffb6ac})
                : actionColors());
        if (row.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) row.getLayoutParams();
            lp.topMargin = lp.bottomMargin = block ? Math.round(6 * row.getResources().getDisplayMetrics().density) : 0;
            row.setLayoutParams(lp);
        }
        icon.setImageResource(iconFor(row.getContext(), label.getText()));
        icon.setVisibility(View.VISIBLE);
    }

    private static int iconFor(Context c, CharSequence label) {
        if (TextUtils.equals(label, c.getText(R.string.dialog_add_to_playlist))) return R.drawable.hybrid_list_add;
        if (TextUtils.equals(label, c.getText(R.string.add_video_to_new_playlist))) return R.drawable.hybrid_add;
        if (TextUtils.equals(label, c.getText(R.string.dialog_block_channel))) return R.drawable.hybrid_blocked_channels;
        if (TextUtils.equals(label, c.getText(R.string.play_next))) return R.drawable.hybrid_user_playlists;
        if (TextUtils.equals(label, c.getText(R.string.open_channel))) return R.drawable.hybrid_channel_uploads;
        if (TextUtils.equals(label, c.getText(R.string.open_playlist))) return R.drawable.hybrid_my_videos;
        if (TextUtils.equals(label, c.getText(R.string.subscribe_unsubscribe_from_channel))
                || TextUtils.equals(label, c.getText(R.string.subscribe_to_channel))
                || TextUtils.equals(label, c.getText(R.string.unsubscribe_from_channel))) return R.drawable.hybrid_notifications;
        if (TextUtils.equals(label, c.getText(R.string.pin_playlist))) return R.drawable.hybrid_pin;
        if (TextUtils.equals(label, c.getText(R.string.save_playlist))) return R.drawable.hybrid_layers;
        if (TextUtils.equals(label, c.getText(R.string.refresh_section))) return R.drawable.hybrid_refresh;
        if (TextUtils.equals(label, c.getText(R.string.unpin_from_sidebar))) return R.drawable.hybrid_unpin;
        if (TextUtils.equals(label, c.getText(R.string.move_section_up))) return R.drawable.hybrid_up;
        if (TextUtils.equals(label, c.getText(R.string.move_section_down))) return R.drawable.hybrid_down;
        if (TextUtils.equals(label, c.getText(R.string.rename_section))) return R.drawable.hybrid_rename;
        return R.drawable.hybrid_more;
    }
}
