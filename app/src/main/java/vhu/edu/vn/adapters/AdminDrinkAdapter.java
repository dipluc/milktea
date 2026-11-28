package vhu.edu.vn.adapters;

import android.content.Context;
import android.graphics.Color;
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
import vhu.edu.vn.utils.MoneyFormatter;

public class AdminDrinkAdapter extends BaseAdapter {
    private final Context context;
    private final List<Drink> drinks;
    private OnAdminDrinkActionListener actionListener;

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
        TextView tvCategory;
        TextView tvPrice;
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
            holder.tvCategory = convertView.findViewById(R.id.tv_admin_drink_category);
            holder.tvPrice = convertView.findViewById(R.id.tv_admin_drink_price);
            holder.btnMenu = convertView.findViewById(R.id.btn_admin_item_menu);
            holder.tvStatusLabel = convertView.findViewById(R.id.tv_admin_status_label);
            holder.swAvailability = convertView.findViewById(R.id.sw_admin_availability);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Drink drink = getItem(position);
        holder.tvName.setText(drink.getName());
        holder.tvPrice.setText(MoneyFormatter.format(drink.getBasePrice()));

        String catName = getCategoryName(drink.getCategoryId());
        holder.tvCategory.setText(catName);

        DrinkAdapter.bindDrinkImage(drink.getImageUri(), holder.imgDrink);

        boolean available = drink.isAvailable();
        holder.swAvailability.setOnCheckedChangeListener(null);
        holder.swAvailability.setChecked(available);

        if (available) {
            holder.tvStatusLabel.setText("Đang bán");
            holder.tvStatusLabel.setTextColor(Color.parseColor("#FF087F90"));
            holder.root.setAlpha(1.0f);
        } else {
            holder.tvStatusLabel.setText("Tạm hết hàng");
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
        if (catId == 1) return "Trà sữa";
        if (catId == 2) return "Trà trái cây";
        if (catId == 3) return "Cà phê";
        if (catId == 4) return "Đá xay";
        if (catId == 5) return "Topping & Ăn vặt";
        return "Danh mục khác";
    }
}
