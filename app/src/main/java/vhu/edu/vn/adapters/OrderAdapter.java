package vhu.edu.vn.adapters;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.List;

import vhu.edu.vn.R;
import vhu.edu.vn.models.Order;
import vhu.edu.vn.models.OrderItem;
import vhu.edu.vn.utils.LocaleHelper;
import vhu.edu.vn.utils.MoneyFormatter;

public class OrderAdapter extends BaseAdapter {
    private final Context context;
    private final List<Order> orders;

    public OrderAdapter(Context context, List<Order> orders) {
        this.context = context;
        this.orders = orders;
    }

    @Override
    public int getCount() {
        return orders.size();
    }

    @Override
    public Order getItem(int position) {
        return orders.get(position);
    }

    @Override
    public long getItemId(int position) {
        return orders.get(position).getId();
    }

    private static class ViewHolder {
        TextView tvCode;
        TextView tvStatus;
        TextView tvDate;
        TextView tvSummary;
        TextView tvTotal;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_order, parent, false);
            holder = new ViewHolder();
            holder.tvCode = convertView.findViewById(R.id.tv_order_code);
            holder.tvStatus = convertView.findViewById(R.id.tv_order_status);
            holder.tvDate = convertView.findViewById(R.id.tv_order_date);
            holder.tvSummary = convertView.findViewById(R.id.tv_order_items_summary);
            holder.tvTotal = convertView.findViewById(R.id.tv_order_total);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Order order = getItem(position);
        holder.tvCode.setText(order.getOrderCode());
        holder.tvStatus.setText(LocaleHelper.orderStatusText(context, order));

        // Status badge color
        switch (order.getStatus()) {
            case Order.STATUS_PENDING:
                holder.tvStatus.setTextColor(Color.parseColor("#FF087F90"));
                break;
            case Order.STATUS_PREPARING:
                holder.tvStatus.setTextColor(Color.parseColor("#FFE65100")); // Orange
                break;
            case Order.STATUS_DELIVERING:
                holder.tvStatus.setTextColor(Color.parseColor("#FF5E35B1")); // Purple
                break;
            case Order.STATUS_COMPLETED:
                holder.tvStatus.setTextColor(Color.parseColor("#FF2E7D32")); // Green
                break;
            case Order.STATUS_CANCELLED:
                holder.tvStatus.setTextColor(Color.parseColor("#FFB84053")); // Red
                break;
        }

        String pickup = (order.getPickupTime() != null && !order.getPickupTime().isEmpty())
                ? context.getString(R.string.order_card_pickup_fmt, order.getPickupTime()) : "";
        holder.tvDate.setText(context.getString(R.string.order_card_placed_fmt, order.getCreatedAt()) + pickup);

        // Build items summary
        StringBuilder sb = new StringBuilder();
        if (order.getOrderItems() != null && !order.getOrderItems().isEmpty()) {
            sb.append(context.getString(R.string.order_card_items_fmt, order.getOrderItems().size()));
            for (int i = 0; i < order.getOrderItems().size(); i++) {
                OrderItem oi = order.getOrderItems().get(i);
                sb.append(LocaleHelper.translateDrinkName(context, oi.getDrinkName()));
                if (i < order.getOrderItems().size() - 1) {
                    sb.append(", ");
                }
            }
        } else {
            sb.append(context.getString(R.string.order_card_default_summary));
        }
        holder.tvSummary.setText(sb.toString());

        holder.tvTotal.setText(MoneyFormatter.format(order.getTotalAmount()));

        return convertView;
    }
}
