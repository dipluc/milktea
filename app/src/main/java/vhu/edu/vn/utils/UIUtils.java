package vhu.edu.vn.utils;

import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridView;
import android.widget.ListAdapter;
import android.widget.ListView;

public class UIUtils {

    public abstract static class OnSingleClickListener implements View.OnClickListener {
        private static final long MIN_CLICK_INTERVAL = 500L;
        private long lastClickTime = 0L;

        public abstract void onSingleClick(View v);

        @Override
        public void onClick(View v) {
            long currentClickTime = SystemClock.uptimeMillis();
            if (currentClickTime - lastClickTime >= MIN_CLICK_INTERVAL) {
                lastClickTime = currentClickTime;
                onSingleClick(v);
            }
        }
    }

    public static void setSingleClickListener(View view, View.OnClickListener listener) {
        if (view == null) return;
        view.setOnClickListener(new OnSingleClickListener() {
            @Override
            public void onSingleClick(View v) {
                if (listener != null) {
                    listener.onClick(v);
                }
            }
        });
    }

    public static void setListViewHeightBasedOnChildren(ListView listView) {
        ListAdapter listAdapter = listView.getAdapter();
        if (listAdapter == null) return;

        float density = listView.getContext().getResources().getDisplayMetrics().density;
        int width = listView.getWidth();
        if (width <= 0) {
            width = listView.getContext().getResources().getDisplayMetrics().widthPixels - (int) (72 * density);
        }

        int totalHeight = 0;
        int count = listAdapter.getCount();
        for (int i = 0; i < count; i++) {
            View listItem = listAdapter.getView(i, null, listView);
            listItem.measure(
                    View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            );
            totalHeight += listItem.getMeasuredHeight();
        }

        ViewGroup.LayoutParams params = listView.getLayoutParams();
        params.height = totalHeight + (listView.getDividerHeight() * Math.max(0, count - 1)) + (int) (12 * density);
        listView.setLayoutParams(params);
        listView.requestLayout();
    }

    public static void setGridViewHeightBasedOnChildren(GridView gridView, int numColumns) {
        ListAdapter listAdapter = gridView.getAdapter();
        if (listAdapter == null) return;

        int count = listAdapter.getCount();
        int rows = (int) Math.ceil((double) count / numColumns);
        if (rows == 0) return;

        float density = gridView.getContext().getResources().getDisplayMetrics().density;
        int minItemHeightPx = (int) (96 * density);

        View listItem = listAdapter.getView(0, null, gridView);
        listItem.measure(
                View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        );
        int itemHeight = Math.max(listItem.getMeasuredHeight(), minItemHeightPx);
        int verticalSpacing = gridView.getVerticalSpacing() > 0 ? gridView.getVerticalSpacing() : (int) (8 * density);
        int totalHeight = itemHeight * rows + (verticalSpacing * (rows - 1)) + (int) (16 * density);

        ViewGroup.LayoutParams params = gridView.getLayoutParams();
        params.height = totalHeight;
        gridView.setLayoutParams(params);
        gridView.requestLayout();
    }
}
