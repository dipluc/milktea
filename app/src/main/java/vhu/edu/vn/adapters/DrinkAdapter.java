package vhu.edu.vn.adapters;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;

import java.io.File;
import java.util.List;

import vhu.edu.vn.R;
import vhu.edu.vn.models.Drink;
import vhu.edu.vn.utils.LocaleHelper;
import vhu.edu.vn.utils.MoneyFormatter;

public class DrinkAdapter extends BaseAdapter {
    private final Context context;
    private final List<Drink> drinks;
    private OnDrinkActionListener actionListener;

    public interface OnDrinkActionListener {
        void onFavoriteClick(Drink drink, int position);
        void onQuickAddClick(Drink drink, int position);
    }

    public DrinkAdapter(Context context, List<Drink> drinks) {
        this.context = context;
        this.drinks = drinks;
    }

    public void setOnDrinkActionListener(OnDrinkActionListener listener) {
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
        TextView tvOutOfStock;
        TextView tvDealHot;
        TextView tvName;
        TextView tvDesc;
        TextView tvPrice;
        TextView tvOriginalPrice;
        ImageView btnFavorite;
        ImageView btnQuickAdd;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_drink, parent, false);
            holder = new ViewHolder();
            holder.root = convertView.findViewById(R.id.drink_root);
            holder.imgDrink = convertView.findViewById(R.id.img_drink);
            holder.tvOutOfStock = convertView.findViewById(R.id.tv_out_of_stock);
            holder.tvDealHot = convertView.findViewById(R.id.tv_drink_deal_hot);
            holder.tvName = convertView.findViewById(R.id.tv_drink_name);
            holder.tvDesc = convertView.findViewById(R.id.tv_drink_desc);
            holder.tvPrice = convertView.findViewById(R.id.tv_drink_price);
            holder.tvOriginalPrice = convertView.findViewById(R.id.tv_drink_original_price);
            holder.btnFavorite = convertView.findViewById(R.id.btn_favorite);
            holder.btnQuickAdd = convertView.findViewById(R.id.btn_quick_add);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Drink drink = getItem(position);
        holder.tvName.setText(LocaleHelper.translateDrinkName(context, drink.getName()));
        holder.tvDesc.setText(LocaleHelper.translateDrinkDesc(context, drink.getDescription()));
        if (drink.hasDiscount()) {
            if (holder.tvDealHot != null) {
                holder.tvDealHot.setText(context.getString(R.string.drink_deal_badge_fmt, drink.getDiscountPercent()));
                holder.tvDealHot.setVisibility(View.VISIBLE);
            }
            holder.tvPrice.setText(MoneyFormatter.format(drink.getDiscountedBasePrice()));
            holder.tvPrice.setTextColor(Color.parseColor("#FFB84053"));
            if (holder.tvOriginalPrice != null) {
                holder.tvOriginalPrice.setText(MoneyFormatter.format(drink.getBasePrice()));
                holder.tvOriginalPrice.setPaintFlags(holder.tvOriginalPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                holder.tvOriginalPrice.setVisibility(View.VISIBLE);
            }
        } else {
            if (holder.tvDealHot != null) {
                holder.tvDealHot.setVisibility(View.GONE);
            }
            holder.tvPrice.setText(MoneyFormatter.format(drink.getBasePrice()));
            holder.tvPrice.setTextColor(Color.parseColor("#FF087F90"));
            if (holder.tvOriginalPrice != null) {
                holder.tvOriginalPrice.setPaintFlags(holder.tvOriginalPrice.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
                holder.tvOriginalPrice.setVisibility(View.GONE);
            }
        }

        // Bind Image
        bindDrinkImage(drink.getImageUri(), holder.imgDrink);

        // Availability state
        boolean available = drink.isAvailable();
        if (available) {
            holder.root.setAlpha(1.0f);
            holder.tvOutOfStock.setVisibility(View.GONE);
            holder.btnQuickAdd.setVisibility(View.VISIBLE);
        } else {
            holder.root.setAlpha(0.55f);
            holder.tvOutOfStock.setVisibility(View.VISIBLE);
            holder.btnQuickAdd.setVisibility(View.GONE);
        }

        // Favorite icon color
        if (drink.isFavorite()) {
            holder.btnFavorite.setColorFilter(Color.parseColor("#FFB84053")); // Red/Pink
        } else {
            holder.btnFavorite.setColorFilter(Color.parseColor("#FFACC0CA")); // Grey
        }

        holder.btnFavorite.setOnClickListener(v -> {
            if (actionListener != null) {
                actionListener.onFavoriteClick(drink, position);
            }
        });

        holder.btnQuickAdd.setOnClickListener(v -> {
            if (actionListener != null && drink.isAvailable()) {
                actionListener.onQuickAddClick(drink, position);
            }
        });

        return convertView;
    }

    public static void bindDrinkImage(String imageUri, ImageView imageView) {
        if (imageView == null) return;
        Context context = imageView.getContext();
        int placeholder = R.drawable.img_tra_sua_tran_chau;

        // Resolve the model to load: a Uri, a File, or a drawable resource id.
        Object model;
        if (imageUri == null || imageUri.trim().isEmpty()) {
            model = placeholder;
        } else if (imageUri.startsWith("content://") || imageUri.startsWith("file://")) {
            model = Uri.parse(imageUri);
        } else {
            File file = new File(imageUri);
            if (file.exists()) {
                model = file;
            } else {
                int resId = context.getResources()
                        .getIdentifier(imageUri, "drawable", context.getPackageName());
                model = resId != 0 ? resId : placeholder;
            }
        }

        Glide.with(context)
                .load(model)
                .placeholder(placeholder)
                .error(placeholder)
                .into(imageView);
    }
}
