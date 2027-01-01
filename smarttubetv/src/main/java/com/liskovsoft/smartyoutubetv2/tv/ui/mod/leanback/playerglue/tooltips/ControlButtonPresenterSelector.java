/*
 * Copyright (C) 2014 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */
package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tooltips;

import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.HybridTransport;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.HybridActions;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.PlaybackTransportRowView;
import android.text.TextUtils;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.widget.FrameLayout;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.TwoStateAction;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityEvent;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.leanback.R;
import androidx.leanback.widget.Action;
import androidx.leanback.widget.PlaybackControlsRow;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.PresenterSelector;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.PaddingAction;

/**
 * Displays primary and secondary controls for a {@link PlaybackControlsRow}.
 *
 * Binds to items of type {@link Action}.
 */
public class ControlButtonPresenterSelector extends PresenterSelector {
    private final ControlButtonPresenter mPrimaryPresenter =
            new ControlButtonPresenter(R.layout.lb_control_button_primary);
    private final ControlButtonPresenter mSecondaryPresenter =
            new ControlButtonPresenter(R.layout.lb_control_button_secondary);
    private final Presenter[] mPresenters = new Presenter[]{mPrimaryPresenter};

    public ControlButtonPresenterSelector(boolean tooltipsEnabled) {
        mPrimaryPresenter.tooltipsEnabled = mSecondaryPresenter.tooltipsEnabled = tooltipsEnabled;
    }

    /**
     * Returns the presenter for primary controls.
     */
    public Presenter getPrimaryPresenter() {
        return mPrimaryPresenter;
    }

    /**
     * Returns the presenter for secondary controls.
     */
    public Presenter getSecondaryPresenter() {
        return mSecondaryPresenter;
    }

    /**
     * Always returns the presenter for primary controls.
     */
    @Override
    public Presenter getPresenter(Object item) {
        return mPrimaryPresenter;
    }

    @Override
    public Presenter[] getPresenters() {
        return mPresenters;
    }

    static class ActionViewHolder extends Presenter.ViewHolder {
        ImageView mIcon;
        TextView mLabel;
        View mFocusableView;
        View indicator;
        boolean active;
        boolean avatar;

        void tintIcon(boolean focused) {
            if (avatar) mIcon.clearColorFilter();
            else if (focused) mIcon.setColorFilter(0xff101823);
            else if (active) mIcon.setColorFilter(0xff87d3ff);
            else mIcon.clearColorFilter();
        }

        @android.annotation.TargetApi(21)
        private void styleHybrid(FrameLayout frame, ImageView button) {
            float density = frame.getResources().getDisplayMetrics().density;
            int size = Math.round(40 * density);
            button.setLayoutParams(new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
            button.setBackground(null);
            GradientDrawable focus = new GradientDrawable();
            focus.setCornerRadius(11 * density);
            focus.setColor(0xfffafbfc);
            StateListDrawable states = new StateListDrawable();
            states.addState(new int[]{android.R.attr.state_focused}, focus);
            button.setImageDrawable(states);
            int icon = Math.round(20 * density);
            mIcon.setLayoutParams(new FrameLayout.LayoutParams(icon, icon, Gravity.CENTER));
            frame.setMinimumHeight(Math.round(46 * density));
            indicator = new View(frame.getContext());
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(0xff87d3ff);
            indicator.setBackground(dot);
            int diameter = Math.round(3 * density);
            FrameLayout.LayoutParams mark = new FrameLayout.LayoutParams(diameter, diameter,
                    Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            mark.bottomMargin = Math.round(4 * density);
            frame.addView(indicator, mark);
            button.setOnFocusChangeListener((v, focused) -> {
                tintIcon(focused);
                if (mLabel != null) mLabel.setTextColor(focused ? 0xff101823 : 0xffffffff);
                dot.setColor(focused ? 0xff19577c : 0xff87d3ff);
            });
        }

        public ActionViewHolder(View view) {
            super(view);
            mIcon = (ImageView) view.findViewById(R.id.icon);
            mLabel = (TextView) view.findViewById(R.id.label);
            mFocusableView = view.findViewById(R.id.button);
            if (HybridTransport.enabled(view.getContext()) && view instanceof FrameLayout &&
                    mFocusableView instanceof ImageView) {
                styleHybrid((FrameLayout) view, (ImageView) mFocusableView);
            }
        }
    }

    public static class ControlButtonPresenter extends Presenter {
        private int mLayoutResourceId;
        private boolean tooltipsEnabled;

        ControlButtonPresenter(int layoutResourceId) {
            mLayoutResourceId = layoutResourceId;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(mLayoutResourceId, parent, false);
            return new ActionViewHolder(v);
        }

        // Used inside: com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.ControlBarPresenter.ViewHolder.bindControlToAction()
        // Restore focus: com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.ControlBar.onRequestFocusInDescendants()
        @Override
        public void onBindViewHolder(ViewHolder viewHolder, Object item) {
            Action action = (Action) item;
            ActionViewHolder vh = (ActionViewHolder) viewHolder;

            int outline = vh.indicator != null ? HybridActions.icon(action) : 0;
            if (outline != 0) vh.mIcon.setImageResource(outline);
            else vh.mIcon.setImageDrawable(action.getIcon());
            if (vh.indicator != null) {
                vh.mFocusableView.setTag(R.id.button, action.getId());
                vh.avatar = outline == 0 && action instanceof PaddingAction;
                vh.active = action instanceof TwoStateAction &&
                        ((TwoStateAction) action).getIndex() == TwoStateAction.INDEX_ON;
                vh.indicator.setVisibility(vh.active ? View.VISIBLE : View.GONE);
                vh.tintIcon(vh.mFocusableView.isFocused());
                vh.mIcon.setPadding(0, 0, 0, 0);
            }
            if (outline == 0 && action instanceof PaddingAction) {
                int padding = ((PaddingAction) action).getPadding();
                if (padding > 0) {
                    vh.mIcon.setPadding(padding, padding, padding, padding);
                }
            }
            if (vh.mLabel != null) {
                if (action.getIcon() == null) {
                    vh.mLabel.setText(action.getLabel1());
                } else {
                    vh.mLabel.setText(null);
                }
            }
            CharSequence contentDescription = TextUtils.isEmpty(action.getLabel2())
                    ? action.getLabel1() : action.getLabel2();
            if (!TextUtils.equals(vh.mFocusableView.getContentDescription(), contentDescription)) {
                vh.mFocusableView.setContentDescription(contentDescription);
                if (vh.indicator != null && vh.mFocusableView.isFocused()) {
                    // A toggle can change its label without moving focus.
                    android.view.ViewParent parent = vh.mFocusableView.getParent();
                    while (parent instanceof View) {
                        if (parent instanceof PlaybackTransportRowView) {
                            ((PlaybackTransportRowView) parent).updateHint(vh.mFocusableView);
                            break;
                        }
                        parent = parent.getParent();
                    }
                }
                vh.mFocusableView.sendAccessibilityEvent(
                        AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED);

                // MOD: enable control tooltips
                if (tooltipsEnabled && !HybridTransport.enabled(vh.view.getContext())) {
                    TooltipCompatHandler.setTooltipText(vh.mFocusableView, action.getLabel1());
                }
            }
        }

        @Override
        public void onUnbindViewHolder(ViewHolder viewHolder) {
            ActionViewHolder vh = (ActionViewHolder) viewHolder;
            vh.mIcon.setImageDrawable(null);
            if (vh.mLabel != null) {
                vh.mLabel.setText(null);
            }
            if (vh.indicator != null) vh.mFocusableView.setTag(R.id.button, null);
            vh.mFocusableView.setContentDescription(null);
        }

        @Override
        public void setOnClickListener(ViewHolder viewHolder,
                                       View.OnClickListener listener) {
            ((ActionViewHolder) viewHolder).mFocusableView.setOnClickListener(listener);
        }

        public void setOnLongClickListener(ViewHolder viewHolder,
                                       View.OnLongClickListener listener) {
            ((ActionViewHolder) viewHolder).mFocusableView.setOnLongClickListener(listener);
        }
    }
}
