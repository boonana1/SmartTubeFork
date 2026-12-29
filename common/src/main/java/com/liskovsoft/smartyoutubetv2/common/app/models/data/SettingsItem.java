package com.liskovsoft.smartyoutubetv2.common.app.models.data;

import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;

public class SettingsItem {
    public final AppDialogPresenter.Preview preview;
    public final String title;
    public final Runnable onClick;
    public int imageResId;

    public SettingsItem(String title, Runnable onClick) {
        this(title, onClick, -1);
    }

    public SettingsItem(String title, Runnable onClick, int imageResId) {
        this(title, onClick, imageResId, null);
    }

    public SettingsItem(String title, Runnable onClick, int imageResId, AppDialogPresenter.Preview preview) {
        this.preview = preview;
        this.title = title;
        this.onClick = onClick;
        this.imageResId = imageResId;
    }
}
