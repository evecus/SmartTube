package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.headers;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.View.OnLayoutChangeListener;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.leanback.app.HeadersSupportFragment;
import androidx.leanback.widget.ItemBridgeAdapter;
import androidx.leanback.widget.Row;
import androidx.leanback.widget.RowHeaderPresenter;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.helpers.KeyHelpers;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AccountSelectionPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;

public class ExtendedHeadersSupportFragment extends HeadersSupportFragment {
    public interface OnHeaderLongPressedListener {
        /**
         * Called when a header item has been long pressed.
         *
         * @param viewHolder Row ViewHolder object corresponding to the selected Header.
         * @param row Row object corresponding to the selected Header.
         */
        void onHeaderLongPressed(RowHeaderPresenter.ViewHolder viewHolder, Row row);
    }

    private OnHeaderLongPressedListener mOnHeaderLongPressedListener;

    public ExtendedHeadersSupportFragment() {
        Helpers.setField(this, "mAdapterListener", mCustomAdapterListener);
    }

    public void setOnHeaderLongPressedListener(OnHeaderLongPressedListener listener) {
        mOnHeaderLongPressedListener = listener;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Mobile/tablet adaptation: fill the sidebar top bar (search + account items).
        // The bar lives inside the sidebar layout, above the header items, so it never
        // floats on top of them (e.g. it doesn't cover the first item anymore).
        setupSidebarTopBar(view);
    }

    /**
     * Mobile/tablet adaptation: add search + account action items to the top of the sidebar.
     * Items are styled like regular header items (icon + label), same level as Home etc.
     */
    private void setupSidebarTopBar(View root) {
        ViewGroup topBar = root.findViewById(R.id.sidebar_top_bar);

        if (topBar == null || topBar.getChildCount() > 0) {
            return;
        }

        Context context = topBar.getContext();

        // Align the bar with the header items (same paddings as the headers grid)
        int padStart = resolveDimenAttr(context, R.attr.browsePaddingStart);
        int padTop = resolveDimenAttr(context, R.attr.browsePaddingTop);
        int spacing = context.getResources()
                .getDimensionPixelSize(R.dimen.browse_headers_vertical_spacing);
        topBar.setPadding(padStart, padTop, 0, spacing);

        topBar.addView(createSidebarAction(
                context,
                R.drawable.ic_sidebar_search,
                context.getString(R.string.action_search),
                v -> SearchPresenter.instance(context).startSearch(null)
        ));
        topBar.addView(createSidebarAction(
                context,
                R.drawable.browse_title_account,
                context.getString(R.string.settings_accounts),
                v -> AccountSelectionPresenter.instance(context).nextAccountOrDialog()
        ));
    }

    /**
     * Mobile/tablet adaptation: create a sidebar action item styled like a header item
     * (icon + label), so it looks like it sits on the same level as Home etc.
     */
    private View createSidebarAction(Context context, int iconRes, String label, View.OnClickListener listener) {
        // Reuse the same layout as the regular header items
        View view = LayoutInflater.from(context).inflate(R.layout.icon_header_item, null);
        view.setAlpha(1f); // header items start semi-transparent, actions stay fully visible
        view.setFocusable(true);
        view.setOnClickListener(listener);

        ImageView iconView = view.findViewById(R.id.header_icon);
        if (iconView != null) {
            Drawable icon = ContextCompat.getDrawable(context, iconRes);
            if (icon != null) {
                icon.setAlpha(255);
                iconView.setImageDrawable(icon);
            }
        }

        TextView labelView = view.findViewById(R.id.header_label);
        if (labelView != null) {
            labelView.setText(label);
        }

        // Same vertical spacing as between the header items
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = context.getResources()
                .getDimensionPixelSize(R.dimen.browse_headers_vertical_spacing);
        view.setLayoutParams(lp);

        return view;
    }

    private static int resolveDimenAttr(Context context, int attr) {
        TypedValue value = new TypedValue();
        if (context.getTheme().resolveAttribute(attr, value, true)) {
            return TypedValue.complexToDimensionPixelSize(
                    value.data, context.getResources().getDisplayMetrics());
        }
        return 0;
    }

    private final ItemBridgeAdapter.AdapterListener mCustomAdapterListener =
            new ItemBridgeAdapter.AdapterListener() {
                @Override
                public void onCreate(final ItemBridgeAdapter.ViewHolder viewHolder) {
                    ItemBridgeAdapter.Wrapper wrapper = (ItemBridgeAdapter.Wrapper) Helpers.getField(ExtendedHeadersSupportFragment.this, "mWrapper");
                    OnLayoutChangeListener layoutChangeListener = (OnLayoutChangeListener) Helpers.getField(ExtendedHeadersSupportFragment.this, "sLayoutChangeListener");

                    View headerView = viewHolder.getViewHolder().view;
                    headerView.setOnClickListener(v -> {
                        OnHeaderClickedListener onHeaderClickedListener =
                                (OnHeaderClickedListener) Helpers.getField(ExtendedHeadersSupportFragment.this, "mOnHeaderClickedListener");
                        if (onHeaderClickedListener != null) {
                            onHeaderClickedListener.onHeaderClicked(
                                    (RowHeaderPresenter.ViewHolder) viewHolder.getViewHolder(),
                                    (Row) viewHolder.getItem());
                        }
                    });

                    // NEW CODE
                    headerView.setOnLongClickListener(v -> {
                        if (mOnHeaderLongPressedListener != null) {
                            mOnHeaderLongPressedListener.onHeaderLongPressed(
                                    (RowHeaderPresenter.ViewHolder) viewHolder.getViewHolder(),
                                    (Row) viewHolder.getItem());
                            return true; // don't provoke single click event
                        }

                        return false; // work as usual
                    });

                    // NEW CODE
                    headerView.setOnKeyListener((v, keyCode, event) -> {
                        if (mOnHeaderLongPressedListener != null) {
                            if (KeyHelpers.isMenuKey(keyCode)) {
                                if (event.getAction() == KeyEvent.ACTION_DOWN) {
                                    mOnHeaderLongPressedListener.onHeaderLongPressed(
                                            (RowHeaderPresenter.ViewHolder) viewHolder.getViewHolder(),
                                            (Row) viewHolder.getItem());
                                }
                            }
                        }

                        return false; // enable navigation events
                    });

                    if (wrapper != null) {
                        viewHolder.itemView.addOnLayoutChangeListener(layoutChangeListener);
                    } else {
                        headerView.addOnLayoutChangeListener(layoutChangeListener);
                    }
                }

            };
}
