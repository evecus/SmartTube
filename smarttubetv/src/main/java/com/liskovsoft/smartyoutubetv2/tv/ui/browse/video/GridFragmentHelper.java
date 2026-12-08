package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.Resources;
import android.graphics.Insets;
import android.graphics.Rect;
import android.os.Build.VERSION;
import android.util.DisplayMetrics;
import android.util.Pair;
import android.view.WindowInsets;
import android.view.WindowManager;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseActivity;

import java.util.HashMap;
import java.util.Map;

public class GridFragmentHelper {
    private static final Map<Long, Pair<Integer, Integer>> sCardDimensPx = new HashMap<>();
    private static final Map<Long, Float> sMaxColsNum = new HashMap<>();
    private static final Runnable sInvalidate = GridFragmentHelper::invalidate;
    private static final int MIN_ADAPTER_SIZE = 6;

    private static void invalidate() {
        sCardDimensPx.clear();
        sMaxColsNum.clear();
    }

    /**
     * Max number of cards that could fit horizontally
     */
    public static int getMaxColsNum(Context context, int cardWidthResId) {
        return getMaxColsNum(context, cardWidthResId, 1.0f);
    }

    /**
     * Max number of cards that could fit horizontally
     */
    public static int getMaxColsNum(Context context, int cardWidthResId, float cardScale) {
        return toColsNum(context, getMaxColsNumFloat(context, cardWidthResId, cardScale));
    }

    /**
     * Cache key. Contains the available width, so the cache stays valid after the screen rotation,
     * split-screen resize, folding etc.
     */
    private static long getKey(Context context, int resId) {
        return ((long) getAvailableWidthPx(context) << 32) | (resId & 0xFFFFFFFFL);
    }

    /**
     * Width (px) of the area the cards could occupy.<br/>
     * TV: the longest side of the screen (the app is landscape only there).<br/>
     * Phone/tablet: the current window width (changes with orientation).
     */
    private static int getAvailableWidthPx(Context context) {
        Resources res = context.getResources();
        boolean isTv = MotherActivity.isTvDevice(context);
        Activity activity = findActivity(context);
        int displayWidthPx;

        if (VERSION.SDK_INT >= 30 && activity != null && (!isTv || Helpers.isCutoutMode(activity))) {
            // Takes into the account screen orientation, cutout/notch and split-screen
            Rect bounds = activity.getSystemService(WindowManager.class)
                    .getCurrentWindowMetrics().getBounds();

            displayWidthPx = isTv ? Math.max(bounds.width(), bounds.height()) : bounds.width();

            if (!isTv) {
                // Exclude the side system bars/cutouts (e.g. the navigation bar in landscape)
                Insets insets = activity.getSystemService(WindowManager.class)
                        .getCurrentWindowMetrics().getWindowInsets()
                        .getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                displayWidthPx -= insets.left + insets.right;
            }
        } else {
            DisplayMetrics displayMetrics = res.getDisplayMetrics();
            displayWidthPx = isTv ? Math.max(displayMetrics.widthPixels, displayMetrics.heightPixels) : displayMetrics.widthPixels;
        }

        if (!isTv && isPermanentSidebar(activity, res)) {
            // Tablets keep the category sidebar on the screen all the time
            displayWidthPx -= res.getDimensionPixelSize(R.dimen.lb_browse_headers_width);
        }

        return Math.max(displayWidthPx, 1);
    }

    private static Activity findActivity(Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof Activity) {
                return (Activity) context;
            }
            context = ((ContextWrapper) context).getBaseContext();
        }

        return null;
    }

    /**
     * Tablets show the category sidebar next to the content on the browse screen.
     */
    private static boolean isPermanentSidebar(Activity activity, Resources res) {
        return activity instanceof BrowseActivity && res.getBoolean(R.bool.is_tablet);
    }

    private static float getMaxColsNumFloat(Context context, int cardWidthResId, float cardScale) {
        long key = getKey(context, cardWidthResId);
        Float maxColsNum = sMaxColsNum.get(key);

        if (maxColsNum != null) {
            return maxColsNum;
        }

        ViewManager.instance(context).addOnFinish(sInvalidate);

        maxColsNum = getMaxColsNumFloatInt(context, cardWidthResId, cardScale);

        sMaxColsNum.put(key, maxColsNum);

        return maxColsNum;
    }

    private static float getMaxColsNumFloatInt(Context context, int cardWidthResId, float cardScale) {
        float uiScale = MainUIData.instance(context).getUIScale();

        Resources res = context.getResources();
        int displayWidthPx = getAvailableWidthPx(context);

        float cardWidthPx = res.getDimensionPixelSize(cardWidthResId) * cardScale;
        float cardSpacingPx = res.getDimensionPixelSize(R.dimen.grid_item_horizontal_spacing);

        if (!MotherActivity.isTvDevice(context)) {
            // Phone/tablet: the grid has a fixed margin on each side (instead of 10% of the screen)
            float marginPx = res.getDimensionPixelSize(R.dimen.grid_horizontal_margin) * 2;
            return Math.max((displayWidthPx - marginPx) / (cardWidthPx + cardSpacingPx), 1f);
        }

        // Get into consideration space from grid sides
        return (displayWidthPx - displayWidthPx * 0.1f * uiScale) / (cardWidthPx + cardSpacingPx);
    }

    /**
     * Number of whole columns.<br/>
     * On phones a column is added when it is almost fit (the cards are shrunk a bit to compensate),
     * otherwise the small screens ends up with a single huge card in the row.
     */
    private static int toColsNum(Context context, float colsNum) {
        if (!MotherActivity.isTvDevice(context)) {
            colsNum += 0.15f;
        }

        return Math.max((int) colsNum, 1);
    }

    public static Pair<Integer, Integer> getCardDimensPx(Context context, int cardWidthResId, int cardHeightResId, float cardScale) {
        return getCardDimensPx(context, cardWidthResId, cardHeightResId, cardScale, false);
    }

    public static Pair<Integer, Integer> getCardDimensPx(Context context, int cardWidthResId, int cardHeightResId, float cardScale, boolean isSingleColumn) {
        // Height is a part of the key too: several card types may share the same width
        long key = getKey(context, cardWidthResId) ^ ((long) cardHeightResId << 16) ^ (isSingleColumn ? 1L << 62 : 0L);
        Pair<Integer, Integer> cardDimensPx = sCardDimensPx.get(key);
        if (cardDimensPx != null) {
            return cardDimensPx;
        }

        cardDimensPx = getCardDimensPxInt(context, cardWidthResId, cardHeightResId, cardScale, isSingleColumn);

        sCardDimensPx.put(key, cardDimensPx);

        return cardDimensPx;
    }

    /**
     * Calculate card dimension depending on card scale param<br/>
     * Trying to not leave empty space (useful in grids).
     */
    private static Pair<Integer, Integer> getCardDimensPxInt(Context context, int cardWidthResId, int cardHeightResId, float cardScale, boolean isSingleColumn) {
        Resources res = context.getResources();

        float cardWidthPx = res.getDimensionPixelSize(cardWidthResId) * cardScale;
        float cardHeightPx = res.getDimensionPixelSize(cardHeightResId) * cardScale;

        // Get into consideration the space from the grid sides
        float colsNum = getMaxColsNumFloat(context, cardWidthResId, cardScale);
        int colsNumRounded = toColsNum(context, colsNum);
        float colsReminder = (colsNum - colsNumRounded) / colsNumRounded;

        float width = cardWidthPx + cardWidthPx * colsReminder;
        float height = cardHeightPx + cardHeightPx * colsReminder;

        if (isSingleColumn) { // single column grids have a huge margin
            width -= res.getDimensionPixelSize(R.dimen.grid_horizontal_margin);
        }

        return new Pair<>((int) width, (int) height);
    }

    public interface RowFreezer {
        void freeze(boolean freeze);
    }

    public static VideoGroupObjectAdapter findRelatedAdapter(Map<Integer, VideoGroupObjectAdapter> mediaGroupAdapters, VideoGroup group, RowFreezer freezer) {
        return findRelatedAdapter(null, mediaGroupAdapters, group, freezer);
    }

    public static VideoGroupObjectAdapter findRelatedAdapter(Context context, Map<Integer, VideoGroupObjectAdapter> mediaGroupAdapters, VideoGroup group, RowFreezer freezer) {
        if (group == null || mediaGroupAdapters == null) {
            return null;
        }

        int mediaGroupId = group.getId();

        VideoGroupObjectAdapter existingAdapter = mediaGroupAdapters.get(mediaGroupId);

        // Find out could we continue an existing one (vertical scroll YouTube layout)
        if (existingAdapter == null) {
            Float value = context != null ? sMaxColsNum.get(getKey(context, group.isShorts() ? R.dimen.shorts_card_width : R.dimen.card_width)) : null;
            int minAdapterSize = value != null ? value.intValue() : MIN_ADAPTER_SIZE;

            for (VideoGroupObjectAdapter adapter : mediaGroupAdapters.values()) {
                if (canMergeWithGroup(adapter, group)) {
                    // Remain other rows of the same type untitled (usually the such rows share the same titles)
                    group.setTitle(null);

                    if (adapter.size() < minAdapterSize && group.getSize() < minAdapterSize) {
                        int missingCount = minAdapterSize - adapter.size();
                        if (group.getSize() > missingCount) {
                            // Split the group to match 'minAdapterSize'
                            VideoGroup missingGroup = VideoGroup.from(group.getVideos().subList(0, missingCount));
                            missingGroup.setId(missingGroup.hashCode());
                            group.removeAllBefore(missingCount);
                            freezer.freeze(true);
                            adapter.add(missingGroup);
                            freezer.freeze(false);
                        } else {
                            existingAdapter = adapter; // continue inside a caller
                        }
                        break;
                    }
                }
            }
        }

        return existingAdapter;
    }

    private static boolean canMergeWithGroup(VideoGroupObjectAdapter adapter, VideoGroup group) {
        if (adapter.isEmpty())
            return false;

        VideoGroup lastGroup = adapter.getAll().get(adapter.size() - 1).getGroup();
        boolean matchedRowFound = lastGroup != null
                && lastGroup.getMediaGroup() != null
                && lastGroup.getMediaGroup().getNextPageKey() == null
                && group.getMediaGroup() != null
                && group.getMediaGroup().getNextPageKey() == null
                && lastGroup.getType() == group.getType()
                && lastGroup.isShorts() == group.isShorts()
                && (Helpers.equals(lastGroup.getTitle(), group.getTitle())
                    || lastGroup.getTitle() == null); // we could set title to null in the previous iteration
        return matchedRowFound;
    }
}
