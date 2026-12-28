package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video;

import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.leanback.widget.ListRowPresenter;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.presenter.VideoCardPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFragment;
import androidx.annotation.Nullable;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;

public class VideoRowsFragment extends MultipleRowsFragment {
    private static final String HOME = "home";
    private boolean hybrid;
    private HybridHome home;

    public static VideoRowsFragment forSection(long id) {
        VideoRowsFragment fragment = new VideoRowsFragment();
        Bundle args = new Bundle();
        args.putBoolean(HOME, id == MediaGroup.TYPE_HOME);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        hybrid = Build.VERSION.SDK_INT >= 21 && getArguments() != null && getArguments().getBoolean(HOME)
                && getParentFragment() instanceof BrowseFragment
                && MainUIData.instance(requireContext()).getColorScheme().browseThemeResId == R.style.App_Theme_AppleTv_Browse;
        super.onCreate(savedInstanceState);

        if (getMainFragmentAdapter().getFragmentHost() != null) {
            getMainFragmentAdapter().getFragmentHost().notifyDataReady(getMainFragmentAdapter());
        }
    }

    @Override
    protected VideoCardPresenter createCardPresenter() {
        return hybrid ? new HybridCards() : super.createCardPresenter();
    }

    @Override
    protected ListRowPresenter createRowPresenter() {
        return hybrid ? new HybridCards.Rows() : super.createRowPresenter();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle state) {
        View rows = super.onCreateView(inflater, container, state);
        if (!hybrid) return rows;
        home = new HybridHome((BrowseFragment) getParentFragment(), rows);
        return home;
    }

    @Override
    public void setAlignment(int offset) {
        super.setAlignment(home == null ? offset : home.dp(40));
    }

    @Override
    protected void updateBackground(Video video) {
        if (home != null) home.select(video);
        else super.updateBackground(video);
    }

    @Override
    public void clear() {
        if (home != null) home.clearPreview();
        super.clear();
    }

    @Override
    public void onDestroyView() {
        if (home != null) home.clearPreview();
        home = null;
        super.onDestroyView();
    }

    @Override
    protected VideoGroupPresenter getMainPresenter() {
        return BrowsePresenter.instance(getContext());
    }

    @Override
    public void setExpand(boolean expand) {
        // force expand by default
        super.setExpand(true);
        if (home != null) home.showRail(expand);
    }
}
