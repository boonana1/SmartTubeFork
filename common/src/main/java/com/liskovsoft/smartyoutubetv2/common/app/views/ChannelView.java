package com.liskovsoft.smartyoutubetv2.common.app.views;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;

public interface ChannelView {
    void update(VideoGroup videoGroup);
    void setPosition(int index);
    default void focusSearchResults() {
        setPosition(1);
    }
    void showProgressBar(boolean show);
    void clear();
}
