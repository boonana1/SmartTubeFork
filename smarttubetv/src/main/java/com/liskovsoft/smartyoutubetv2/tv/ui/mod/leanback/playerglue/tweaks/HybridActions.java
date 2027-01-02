package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks;

import android.view.View;
import com.liskovsoft.smartyoutubetv2.common.utils.AppDialogUtil;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import androidx.leanback.widget.Action;
import androidx.leanback.widget.PlaybackControlsRow;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerConstants;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.ChannelAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.PlaybackModeAction;

/** Presentation only. Never replace the adapter action, its labels or its key bindings. */
public final class HybridActions {
    private HybridActions() {}

    static CharSequence hint(View focused, String speedLabel) {
        CharSequence label = focused.getContentDescription();
        Object key = focused.getTag(R.id.button);
        if (!(key instanceof Long) || android.text.TextUtils.isEmpty(label)) return label;
        long id = (Long) key;
        PlayerData settings = PlayerData.instance(focused.getContext());
        if (id == R.id.action_video_speed) {
            if (speedLabel != null) return label + " · " + speedLabel;
            PlaybackView player = PlaybackPresenter.instance(focused.getContext()).getView();
            if (player != null && player.isEngineInitialized()) {
                float speed = player.getSpeed();
                if (speed > 0) return label + " · " + java.text.NumberFormat.getInstance().format(speed) + "×";
            }
        } else if (id == R.id.action_seek_interval) {
            int ms = settings.getSeekIncrementMs();
            if (ms > 0 && ms % 1000 == 0) return label + " · " +
                    focused.getResources().getQuantityString(R.plurals.seconds, ms / 1000, ms / 1000);
        } else if (id == R.id.action_video_zoom) {
            String mode = AppDialogUtil.aspectLabel(focused.getContext(), settings.getAspectRatio());
            if (settings.getAspectRatio() == PlayerConstants.ASPECT_RATIO_DEFAULT) {
                PlaybackView player = PlaybackPresenter.instance(focused.getContext()).getView();
                FormatItem format = player != null && player.isEngineInitialized() ? player.getVideoFormat() : null;
                if (format != null && format.getWidth() > 0 && format.getHeight() > 0) {
                    int w = format.getWidth(), h = format.getHeight();
                    int divisor = java.math.BigInteger.valueOf(w).gcd(java.math.BigInteger.valueOf(h)).intValue();
                    if (h / divisor <= 32) mode = (w / divisor) + ":" + (h / divisor);
                }
            }
            int zoom = settings.getZoomPercents();
            return label + " · " + mode + (zoom > 0 ? " · " + zoom + "%" : "");
        }
        return label;
    }

    public static int icon(Action action) {
        if (action instanceof ChannelAction && ((ChannelAction) action).getPadding() > 0) return 0;
        if (action instanceof PlaybackControlsRow.PlayPauseAction &&
                ((PlaybackControlsRow.PlayPauseAction) action).getIndex() == PlaybackControlsRow.PlayPauseAction.INDEX_PAUSE)
            return R.drawable.hybrid_player_pause;
        if (action instanceof PlaybackModeAction) {
            switch (((PlaybackModeAction) action).getIndex()) {
                case PlayerConstants.PLAYBACK_MODE_ONE: return R.drawable.hybrid_player_once;
                case PlayerConstants.PLAYBACK_MODE_CLOSE: return R.drawable.hybrid_player_stop;
                case PlayerConstants.PLAYBACK_MODE_SHUFFLE: return R.drawable.hybrid_player_shuffle;
                case PlayerConstants.PLAYBACK_MODE_LIST: return R.drawable.hybrid_player_list_video;
                case PlayerConstants.PLAYBACK_MODE_REVERSE_LIST: return R.drawable.hybrid_player_reverse;
                case PlayerConstants.PLAYBACK_MODE_PAUSE: return R.drawable.hybrid_player_repeat_pause;
            }
        }
        long id = action.getId();
        if (id == R.id.lb_control_play_pause) return R.drawable.hybrid_player_play;
        if (id == R.id.lb_control_skip_previous) return R.drawable.hybrid_player_skip_back;
        if (id == R.id.lb_control_skip_next) return R.drawable.hybrid_player_skip_forward;
        if (id == R.id.action_repeat) return R.drawable.hybrid_player_repeat_2;
        if (id == R.id.action_video_speed) return R.drawable.hybrid_player_gauge;
        if (id == R.id.action_pip) return R.drawable.hybrid_player_picture_in_picture_2;
        if (id == R.id.action_screen_dimming) return R.drawable.hybrid_player_monitor_off;
        if (id == R.id.action_chat) return R.drawable.hybrid_player_message_square_text;
        if (id == R.id.action_search) return R.drawable.hybrid_player_search;
        if (id == R.id.action_share) return R.drawable.hybrid_player_share_2;
        if (id == R.id.action_seek_interval) return R.drawable.hybrid_player_timer;
        if (id == R.id.action_video_zoom) return R.drawable.hybrid_player_scan;
        if (id == R.id.action_rotate) return R.drawable.hybrid_player_rotate_cw;
        if (id == R.id.action_flip) return R.drawable.hybrid_player_flip_horizontal_2;
        if (id == R.id.action_sound_off) return R.drawable.hybrid_player_volume_x;
        if (id == R.id.action_afr) return R.drawable.hybrid_player_monitor_cog;
        if (id == R.id.lb_control_high_quality) return R.drawable.hybrid_player_hd;
        if (id == R.id.action_channel) return R.drawable.hybrid_player_circle_user_round;
        if (id == R.id.action_thumbs_up) return R.drawable.hybrid_player_thumbs_up;
        if (id == R.id.action_thumbs_down) return R.drawable.hybrid_player_thumbs_down;
        if (id == R.id.lb_control_closed_captioning) return R.drawable.hybrid_player_captions;
        if (id == R.id.action_playlist_add) return R.drawable.hybrid_player_list_plus;
        if (id == R.id.action_subscribe) return R.drawable.hybrid_player_user_round_plus;
        if (id == R.id.action_info) return R.drawable.hybrid_player_info;
        if (id == R.id.action_playback_queue) return R.drawable.hybrid_player_list_video;
        if (id == R.id.action_content_block) return R.drawable.hybrid_player_shield_check;
        if (id == R.id.action_video_stats) return R.drawable.hybrid_player_chart_no_axes_column;
        return 0;
    }
}
