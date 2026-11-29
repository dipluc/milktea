package vhu.edu.vn.adapters;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.widget.SwitchCompat;

import java.util.List;

import vhu.edu.vn.R;
import vhu.edu.vn.models.Drink;
import vhu.edu.vn.utils.LocaleHelper;
import vhu.edu.vn.utils.MoneyFormatter;

public class AdminDrinkAdapter extends BaseAdapter {
    private final Context context;
    private final List<Drink> drinks;
    private java.util.Map<Long, Integer> soldCounts = java.util.Collections.emptyMap();
    private OnAdminDrinkActionListener actionListener;

    public void setSoldCounts(vhu.edu.vn.models.DrinkStats stats) {
        if (stats == null) {
            this.soldCounts = java.util.Collections.emptyMap();
            return;
        }
        java.util.Map<Long, Integer> map = new java.util.HashMap<>();
        for (Drink d : drinks) {
            map.put(d.getId(), stats.getSoldCount(d.getId()));
        }
        this.soldCounts = map;
    }

    public interface OnAdminDrinkActionListener {
        void onItemClick(Drink drink, int position);
        void onMenuClick(Drink drink, View anchor, int position);
        void onAvailabilityToggle(Drink drink, boolean isAvailable, int position);
    }

    public AdminDrinkAdapter(Context context, List<Drink> drinks) {
        this.context = context;
        this.drinks = drinks;
    }

    public void setOnAdminDrinkActionListener(OnAdminDrinkActionListener listener) {
        this.actionListener = listener;
    }

    @Override
    public int getCount() {
        return drinks.size();
    }

    @Override
    public Drink getItem(int position) {
        return drinks.get(position);
    }

    @Override
    public long getItemId(int position) {
        return drinks.get(position).getId();
    }

    private static class ViewHolder {
        View root;
        ImageView imgDrink;
        TextView tvName;
        TextView tvDealHotBadge;
        TextView tvCategory;
        TextView tvPrice;
        TextView tvOriginalPrice;
        TextView tvSold;
        ImageView btnMenu;
        TextView tvStatusLabel;
        SwitchCompat swAvailability;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_admin_drink, parent, false);
            holder = new ViewHolder();
            holder.root = convertView.findViewById(R.id.admin_drink_root);
            holder.imgDrink = convertView.findViewById(R.id.img_admin_drink);
            holder.tvName = convertView.findViewById(R.id.tv_admin_drink_name);
            holder.tvDealHotBadge = convertView.findViewById(R.id.tv_admin_deal_hot_badge);
            holder.tvCategory = convertView.findViewById(R.id.tv_admin_drink_category);
            holder.tvPrice = convertView.findViewById(R.id.tv_admin_drink_price);
            holder.tvOriginalPrice = convertView.findViewById(R.id.tv_admin_drink_original_price);
            holder.tvSold = convertView.findViewById(R.id.tv_admin_drink_sold);
            holder.btnMenu = convertView.findViewById(R.id.btn_admin_item_menu);
            holder.tvStatusLabel = convertView.findViewById(R.id.tv_admin_status_label);
            holder.swAvailability = convertView.findViewById(R.id.sw_admin_availability);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Drink drink = getItem(position);
        holder.tvName.setText(LocaleHelper.translateDrinkName(context, drink.getName()));
        if (drink.hasDiscount()) {
            if (holder.tvDealHotBadge != null) {
                holder.tvDealHotBadge.setText(context.getString(R.string.drink_deal_badge_fmt, drink.getDiscountPercent()));
                holder.tvDealHotBadge.setVisibility(View.VISIBLE);
            }
            holder.tvPrice.setText(MoneyFormatter.format(drink.getDiscountedBasePrice()));
            holder.tvPrice.setTextColor(Color.parseColor("#FFB84053"));
            if (holder.tvOriginalPrice != null) {
                holder.tvOriginalPrice.setText(MoneyFormatter.format(drink.getBasePrice()));
                holder.tvOriginalPrice.setPaintFlags(holder.tvOriginalPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                holder.tvOriginalPrice.setVisibility(View.VISIBLE);
            }
        } else {
            if (holder.tvDealHotBadge != null) {
                holder.tvDealHotBadge.setVisibility(View.GONE);
            }
            holder.tvPrice.setText(MoneyFormatter.format(drink.getBasePrice()));
            holder.tvPrice.setTextColor(Color.parseColor("#FF087F90"));
            if (holder.tvOriginalPrice != null) {
                holder.tvOriginalPrice.setPaintFlags(holder.tvOriginalPrice.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
                holder.tvOriginalPrice.setVisibility(View.GONE);
            }
        }
        if (holder.tvSold != null) {
            Integer sold = soldCounts.get(drink.getId());
            int count = sold == null ? 0 : sold;
            holder.tvSold.setText(count > 0
                    ? context.getString(R.string.admin_drink_sold_fmt, count)
                    : context.getString(R.string.admin_drink_no_order));
        }

        String catName = getCategoryName(drink.getCategoryId());
        holder.tvCategory.setText(catName);

        DrinkAdapter.bindDrinkImage(drink.getImageUri(), holder.imgDrink);

        boolean available = drink.isAvailable();
        holder.swAvailability.setOnCheckedChangeListener(null);
        holder.swAvailability.setChecked(available);

        if (available) {
            holder.tvStatusLabel.setText(R.string.admin_drink_selling);
            holder.tvStatusLabel.setTextColor(Color.parseColor("#FF087F90"));
            holder.root.setAlpha(1.0f);
        } else {
            holder.tvStatusLabel.setText(R.string.admin_drink_out_of_stock);
            holder.tvStatusLabel.setTextColor(Color.parseColor("#FF667B84"));
            holder.root.setAlpha(0.65f);
        }

        holder.swAvailability.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (actionListener != null) {
                actionListener.onAvailabilityToggle(drink, isChecked, position);
            }
        });

        holder.btnMenu.setOnClickListener(v -> {
            if (actionListener != null) {
                actionListener.onMenuClick(drink, v, position);
            }
        });

        holder.root.setOnClickListener(v -> {
            if (actionListener != null) {
                actionListener.onItemClick(drink, position);
            }
        });

        return convertView;
    }

    private String getCategoryName(long catId) {
        if (catId == 1) return LocaleHelper.translateCategory(context, "Trà sữa");
        if (catId == 2) return LocaleHelper.translateCategory(context, "Trà trái cây");
        if (catId == 3) return LocaleHelper.translateCategory(context, "Cà phê");
        if (catId == 4) return LocaleHelper.translateCategory(context, "Đá xay");
        if (catId == 5) return LocaleHelper.translateCategory(context, "Topping & Ăn vặt");
        return context.getString(R.string.admin_drink_other_cat);
    }
}
