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
import vhu.edu.vn.dao.DrinkDAO;
import vhu.edu.vn.models.Drink;
import vhu.edu.vn.models.OrderItem;
import vhu.edu.vn.utils.MoneyFormatter;

public class OrderItemAdapter extends BaseAdapter {
    private final Context context;
    private final List<OrderItem> items;
    private final DrinkDAO drinkDAO;

    public OrderItemAdapter(Context context, List<OrderItem> items) {
        this.context = context;
        this.items = items;
        this.drinkDAO = new DrinkDAO(context);
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public OrderItem getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return items.get(position).getId();
    }

    private static class ViewHolder {
        ImageView imgDrink;
        TextView tvDrinkName;
        TextView tvOptions;
        TextView tvUnitPrice;
        TextView tvNote;
        TextView tvQty;
        TextView tvTotal;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_order_line, parent, false);
            holder = new ViewHolder();
            holder.imgDrink = convertView.findViewById(R.id.img_line_drink);
            holder.tvDrinkName = convertView.findViewById(R.id.tv_line_drink_name);
            holder.tvOptions = convertView.findViewById(R.id.tv_line_options);
            holder.tvUnitPrice = convertView.findViewById(R.id.tv_line_unit_price);
            holder.tvNote = convertView.findViewById(R.id.tv_line_note);
            holder.tvQty = convertView.findViewById(R.id.tv_line_qty);
            holder.tvTotal = convertView.findViewById(R.id.tv_line_total);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        OrderItem item = getItem(position);
        holder.tvDrinkName.setText(item.getDrinkName());
        holder.tvOptions.setText(item.getOptionsSummary());

        if (holder.tvUnitPrice != null) {
            holder.tvUnitPrice.setText(MoneyFormatter.format(item.getUnitPrice()) + " / ly");
        }

        if (holder.tvQty != null) {
            holder.tvQty.setText("Số lượng × " + item.getQuantity());
        }

        holder.tvTotal.setText(MoneyFormatter.format(item.getLineTotal()));

        if (holder.imgDrink != null) {
            Drink drink = drinkDAO.getDrinkById(item.getDrinkId(), 0);
            String imageUri = (drink != null) ? drink.getImageUri() : "";
            DrinkAdapter.bindDrinkImage(imageUri, holder.imgDrink);
        }

        return convertView;
    }
}
