package vhu.edu.vn.adapters;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.List;

import vhu.edu.vn.R;
import vhu.edu.vn.models.Category;
import vhu.edu.vn.utils.LocaleHelper;

public class CategoryAdapter extends BaseAdapter {
    private final Context context;
    private final List<Category> categories;
    private long selectedCategoryId = -1; // -1 means all / none

    public CategoryAdapter(Context context, List<Category> categories) {
        this.context = context;
        this.categories = categories;
    }

    public void setSelectedCategoryId(long categoryId) {
        this.selectedCategoryId = categoryId;
        notifyDataSetChanged();
    }

    public long getSelectedCategoryId() {
        return selectedCategoryId;
    }

    @Override
    public int getCount() {
        return categories.size();
    }

    @Override
    public Category getItem(int position) {
        return categories.get(position);
    }

    @Override
    public long getItemId(int position) {
        return categories.get(position).getId();
    }

    private static class ViewHolder {
        View root;
        ImageView imgIcon;
        TextView tvName;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_category, parent, false);
            holder = new ViewHolder();
            holder.root = convertView.findViewById(R.id.category_root);
            holder.imgIcon = convertView.findViewById(R.id.img_category_icon);
            holder.tvName = convertView.findViewById(R.id.tv_category_name);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Category cat = getItem(position);
        holder.tvName.setText(LocaleHelper.translateCategory(context, cat.getName()));

        int iconRes = getIconDrawable(cat.getIcon());
        holder.imgIcon.setImageResource(iconRes);

        boolean isSelected = (cat.getId() == selectedCategoryId);
        holder.imgIcon.setColorFilter(null); // Clear tint for vibrant 3D icons
        if (isSelected) {
            holder.root.setBackgroundResource(R.drawable.bg_rounded_item_category_selected);
            holder.tvName.setTextColor(Color.parseColor("#FF087F90"));
        } else {
            holder.root.setBackgroundResource(R.drawable.bg_rounded_item_category);
            holder.tvName.setTextColor(Color.parseColor("#FF182F38"));
        }

        return convertView;
    }

    private int getIconDrawable(String iconName) {
        if (iconName == null) return R.drawable.ic_3d_cat_tra_sua;
        switch (iconName) {
            case "ic_citrus": return R.drawable.ic_3d_cat_tra_trai_cay;
            case "ic_coffee": return R.drawable.ic_3d_cat_ca_phe;
            case "ic_snowflake": return R.drawable.ic_3d_cat_da_xay;
            case "ic_cookie": return R.drawable.ic_3d_cat_topping;
            case "ic_cup_soda":
            default:
                return R.drawable.ic_3d_cat_tra_sua;
        }
    }
}
