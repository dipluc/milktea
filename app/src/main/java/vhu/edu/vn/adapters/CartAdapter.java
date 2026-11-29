package vhu.edu.vn.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.List;

import vhu.edu.vn.R;
import vhu.edu.vn.models.CartItem;
import vhu.edu.vn.utils.LocaleHelper;
import vhu.edu.vn.utils.MoneyFormatter;

public class CartAdapter extends BaseAdapter {
    private final Context context;
    private final List<CartItem> cartItems;
    private OnCartItemListener listener;

    public interface OnCartItemListener {
        void onQuantityChanged(CartItem item, int newQuantity);
        void onItemDeleted(CartItem item);
        void onItemClick(CartItem item);
    }

    public CartAdapter(Context context, List<CartItem> cartItems) {
        this.context = context;
        this.cartItems = cartItems;
    }

    public void setOnCartItemListener(OnCartItemListener listener) {
        this.listener = listener;
    }

    @Override
    public int getCount() {
        return cartItems.size();
    }

    @Override
    public CartItem getItem(int position) {
        return cartItems.get(position);
    }

    @Override
    public long getItemId(int position) {
        return cartItems.get(position).getId();
    }

    private static class ViewHolder {
        View root;
        ImageView imgDrink;
        TextView tvDrinkName;
        TextView tvOptions;
        TextView tvUnitPrice;
        TextView tvDealHot;
        TextView tvNote;
        TextView tvLineTotal;
        ImageView btnMinus;
        TextView tvQuantity;
        ImageView btnPlus;
        TextView btnEdit;
        TextView btnDelete;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_cart, parent, false);
            holder = new ViewHolder();
            holder.root = convertView.findViewById(R.id.cart_item_root);
            holder.imgDrink = convertView.findViewById(R.id.img_cart_drink);
            holder.tvDrinkName = convertView.findViewById(R.id.tv_cart_drink_name);
            holder.tvOptions = convertView.findViewById(R.id.tv_cart_options);
            holder.tvUnitPrice = convertView.findViewById(R.id.tv_cart_unit_price);
            holder.tvDealHot = convertView.findViewById(R.id.tv_cart_deal_hot);
            holder.tvNote = convertView.findViewById(R.id.tv_cart_note);
            holder.tvLineTotal = convertView.findViewById(R.id.tv_cart_line_total);
            holder.btnMinus = convertView.findViewById(R.id.btn_qty_minus);
            holder.tvQuantity = convertView.findViewById(R.id.tv_cart_quantity);
            holder.btnPlus = convertView.findViewById(R.id.btn_qty_plus);
            holder.btnEdit = convertView.findViewById(R.id.btn_cart_edit);
            holder.btnDelete = convertView.findViewById(R.id.btn_cart_delete);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        CartItem item = getItem(position);
        String drinkName = item.getDrink() != null
                ? LocaleHelper.translateDrinkName(context, item.getDrink().getName())
                : context.getString(R.string.cart_default_drink_name);
        holder.tvDrinkName.setText(drinkName);

        String imageUri = item.getDrink() != null ? item.getDrink().getImageUri() : "";
        DrinkAdapter.bindDrinkImage(imageUri, holder.imgDrink);

        holder.tvOptions.setText(item.getOptionsSummary(context));
        holder.tvUnitPrice.setText(context.getString(R.string.cart_price_per_cup_fmt, MoneyFormatter.format(item.getUnitPrice())));
        if (holder.tvDealHot != null) {
            if (item.getDrink() != null && item.getDrink().hasDiscount()) {
                holder.tvDealHot.setText(context.getString(R.string.drink_deal_badge_fmt, item.getDrink().getDiscountPercent()));
                holder.tvDealHot.setVisibility(View.VISIBLE);
            } else {
                holder.tvDealHot.setVisibility(View.GONE);
            }
        }
        holder.tvQuantity.setText(String.valueOf(item.getQuantity()));
        holder.tvLineTotal.setText(MoneyFormatter.format(item.getLineTotal()));

        if (holder.tvNote != null) {
            holder.tvNote.setVisibility(View.GONE);
        }

        holder.btnMinus.setOnClickListener(v -> {
            if (listener != null) {
                listener.onQuantityChanged(item, item.getQuantity() - 1);
            }
        });

        holder.btnPlus.setOnClickListener(v -> {
            if (listener != null) {
                listener.onQuantityChanged(item, item.getQuantity() + 1);
            }
        });

        if (holder.btnEdit != null) {
            holder.btnEdit.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemClick(item);
                }
            });
        }

        if (holder.btnDelete != null) {
            holder.btnDelete.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemDeleted(item);
                }
            });
        }

        holder.root.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(item);
            }
        });

        return convertView;
    }
}
