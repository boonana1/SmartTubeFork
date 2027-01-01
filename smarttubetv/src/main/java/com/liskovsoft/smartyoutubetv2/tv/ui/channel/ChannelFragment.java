package com.liskovsoft.smartyoutubetv2.tv.ui.channel;

import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.Presenter;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.presenter.ChannelHeaderPresenter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.VideoCardPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.HybridDetailRail;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.HybridCards;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.HybridHome;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelView;
import com.liskovsoft.smartyoutubetv2.common.misc.CrashRestorer;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.presenter.ChannelHeaderPresenter.ChannelHeaderCallback;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.MultipleRowsFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.ProgressBarManager;
import com.liskovsoft.googlecommon.common.helpers.YouTubeHelper;

public class ChannelFragment extends MultipleRowsFragment implements ChannelView {
    private static final String TAG = ChannelFragment.class.getSimpleName();
    private ChannelPresenter mChannelPresenter;
    private ProgressBarManager mProgressBarManager;
    private boolean mIsFragmentCreated;
    private CrashRestorer mCrashRestorer;
    private boolean hybrid;
    private HybridHome panorama;
    private ChannelHeaderCallback channelHeader;
    private ChannelHeaderPresenter search;
    private Presenter.ViewHolder searchHolder;

    @Override protected VideoCardPresenter createCardPresenter() {
        return hybrid ? new HybridCards(this, 0) : super.createCardPresenter();
    }

    @Override protected VideoCardPresenter createShortsPresenter() {
        return hybrid ? HybridCards.forShorts(this) : super.createShortsPresenter();
    }

    @Override protected ListRowPresenter createRowPresenter() {
        return hybrid ? new HybridCards.Rows() : super.createRowPresenter();
    }

    @Override public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle state) {
        View rows = super.onCreateView(inflater, container, state);
        if (!hybrid) return rows;
        FrameLayout root = new FrameLayout(requireContext()) {
            private int searchTarget = R.id.lb_search_bar_speech_orb;

            @Override public boolean dispatchKeyEvent(KeyEvent event) {
                if (searchHolder != null && event.getAction() == KeyEvent.ACTION_DOWN) {
                    View header = searchHolder.view;
                    if (event.getKeyCode() == KeyEvent.KEYCODE_DPAD_UP && rows.hasFocus() && getPosition() == 0) {
                        // Do not let geometric focus search jump sideways into the navigation rail.
                        View target = header.findViewById(searchTarget);
                        if (target == null || !target.isShown() || !target.requestFocus(View.FOCUS_UP)) {
                            header.requestFocus(View.FOCUS_UP);
                        }
                        return true;
                    }
                    if (event.getKeyCode() == KeyEvent.KEYCODE_DPAD_DOWN && header.hasFocus()) {
                        View current = header.findFocus();
                        if (current != null && current.getId() != View.NO_ID) searchTarget = current.getId();
                        rows.requestFocus(View.FOCUS_DOWN);
                        return true;
                    }
                }
                return super.dispatchKeyEvent(event);
            }
        };
        panorama = new HybridHome(this, rows);
        root.addView(panorama);
        if (MainUIData.instance(requireContext()).isChannelSearchBarEnabled()) {
            // Keep the native keyboard, voice provider and sort callbacks outside the scrolling rows.
            search = new ChannelHeaderPresenter();
            search.setHeaderPresenter(null);
            searchHolder = search.onCreateViewHolder(panorama);
            View bar = searchHolder.view.findViewById(R.id.lb_search_bar);
            // The original row reserves 27dp above AND below a 60dp search bar.
            bar.setLayoutParams(new FrameLayout.LayoutParams(-1, panorama.dp(60)));
            View mic = bar.findViewById(R.id.lb_search_bar_speech_orb);
            ((ViewGroup.MarginLayoutParams) mic.getLayoutParams()).setMarginStart(0);
            View field = bar.findViewById(R.id.lb_search_bar_items);
            android.widget.RelativeLayout.LayoutParams fieldParams =
                    (android.widget.RelativeLayout.LayoutParams) field.getLayoutParams();
            fieldParams.width = ViewGroup.LayoutParams.MATCH_PARENT;
            fieldParams.addRule(android.widget.RelativeLayout.START_OF, R.id.search_settings_orb);
            fieldParams.setMarginStart(panorama.dp(8));
            fieldParams.setMarginEnd(panorama.dp(8));
            search.onBindViewHolder(searchHolder, channelHeader);
            HybridChannelSearch.style(bar);
            // The stock search layout requests mic focus during inflation.
            searchHolder.view.clearFocus();
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, panorama.dp(62));
            lp.topMargin = panorama.dp(39);
            lp.setMarginStart(panorama.dp(84));
            lp.width = Math.min(getResources().getDisplayMetrics().widthPixels - panorama.dp(100), panorama.dp(600));
            panorama.addView(searchHolder.view, lp);
        }
        panorama.shadeChannelHeader();
        panorama.showChannel(channelHeader.getChannelTitle(), false, search != null);
        HybridDetailRail.attach(root, panorama);
        return root;
    }

    @Override public void onViewCreated(View view, Bundle state) {
        super.onViewCreated(view, state);
        if (panorama != null) {
            setAlignment(panorama.dp(40));
            androidx.leanback.widget.VerticalGridView grid = getVerticalGridView();
            grid.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                @Override public void onLayoutChange(View v, int l, int t, int r, int b,
                        int oldL, int oldT, int oldR, int oldB) {
                    if (grid.getChildCount() == 0) return;
                    grid.removeOnLayoutChangeListener(this);
                    if (!view.hasFocus() || (searchHolder != null && searchHolder.view.hasFocus())) {
                        grid.requestFocus();
                    }
                }
            });
            grid.requestFocus();
        }
    }

    @Override protected void updateBackground(Video video) {
        if (panorama == null) {
            super.updateBackground(video);
            return;
        }
        panorama.showChannel(channelHeader.getChannelTitle(), getPosition() > 0, search != null);
        panorama.select(video);
    }

    @Override public void focusSearchResults() {
        setPosition(hybrid ? 0 : 1);
        if (panorama != null && getVerticalGridView() != null) getVerticalGridView().requestFocus();
    }

    @Override public void clear() {
        if (panorama != null) panorama.clearPreview();
        super.clear();
    }

    @Override public void onDestroyView() {
        if (search != null) search.onUnbindViewHolder(searchHolder);
        search = null;
        searchHolder = null;
        if (panorama != null) panorama.clearPreview();
        panorama = null;
        super.onDestroyView();
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        hybrid = android.os.Build.VERSION.SDK_INT >= 21 && MainUIData.instance(requireContext())
                .getColorScheme().browseThemeResId == R.style.App_Theme_AppleTv_Browse;
        super.onCreate(null); // Real restore takes place in the presenter

        if (getContext() == null) {
            return;
        }

        mCrashRestorer = new CrashRestorer(getContext(), savedInstanceState);
        mIsFragmentCreated = true;
        mChannelPresenter = ChannelPresenter.instance(getContext());
        mChannelPresenter.setView(this);

        mProgressBarManager = new ProgressBarManager();
        if (hybrid || MainUIData.instance(getContext()).isChannelSearchBarEnabled()) {
            channelHeader = new ChannelHeaderCallback() {
                @Override
                public void onSearchSettingsClicked() {
                    mChannelPresenter.onSearchSettingsClicked();
                }

                @Override
                public boolean onSearchSubmit(String query) {
                    return mChannelPresenter.onSearchSubmit(query);
                }

                @Override
                public String getChannelTitle() {
                    if (mChannelPresenter.getChannel() == null) {
                        return Helpers.startsWith(mChannelPresenter.getChannelId(), "@") ? mChannelPresenter.getChannelId() : null;
                    }

                    String author = mChannelPresenter.getChannel().getAuthor();
                    String title = mChannelPresenter.getChannel().getTitle();
                    String subs = mChannelPresenter.getChannel().subscriberCount;

                    return Helpers.toString(YouTubeHelper.createInfo(Helpers.firstNonNull(author, title), subs));
                }
            };
            if (!hybrid) addHeader(channelHeader);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        // Called when the activity is paused
        mCrashRestorer.persistHeaderIndex(outState, getPosition());
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        if (getActivity() == null) {
            return;
        }

        // Don't move to onCreateView
        mProgressBarManager.setRootView((ViewGroup) getActivity().findViewById(android.R.id.content).getRootView());

        mChannelPresenter.onViewInitialized();
        
        // Restore state after crash
        mCrashRestorer.restoreHeader((idx, video) -> {
            setPosition(idx);
        });
        mCrashRestorer.restorePlayback();
    }

    @Override
    protected VideoGroupPresenter getMainPresenter() {
        return ChannelPresenter.instance(getContext());
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mChannelPresenter.onViewDestroyed();
    }

    public void onFinish() {
        mChannelPresenter.onFinish();
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!mIsFragmentCreated) {
            mChannelPresenter.onViewResumed();
        }

        mIsFragmentCreated = false;
    }

    @Override
    public void showProgressBar(boolean show) {
        if (show) {
            mProgressBarManager.show();
        } else {
            mProgressBarManager.hide();
        }
    }
}
