package vhu.edu.vn.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import androidx.core.view.ViewCompat;

import com.google.android.material.button.MaterialButton;

import java.util.List;
import java.util.Locale;

import vhu.edu.vn.R;
import vhu.edu.vn.models.Customer;
import vhu.edu.vn.utils.MoneyFormatter;

public class CustomerAdapter extends BaseAdapter {
    private static final int COLOR_TEAL = Color.parseColor("#FF087F90");
    private static final int COLOR_TEAL_BG = Color.parseColor("#FFE6F6F4");
    private static final int COLOR_TEAL_STROKE = Color.parseColor("#33087F90");
    private static final int COLOR_ROSE = Color.parseColor("#FFB84053");
    private static final int COLOR_ROSE_BG = Color.parseColor("#FFFCECEF");
    private static final int COLOR_ROSE_STROKE = Color.parseColor("#33B84053");

    private final Context context;
    private final List<Customer> customers;
    private OnCustomerActionListener actionListener;

    public interface OnCustomerActionListener {
        void onToggleLock(Customer customer, int position);
        default void onCustomerClick(Customer customer, int position) {}
    }

    public CustomerAdapter(Context context, List<Customer> customers) {
        this.context = context;
        this.customers = customers;
    }

    public void setOnCustomerActionListener(OnCustomerActionListener listener) {
        this.actionListener = listener;
    }

    @Override
    public int getCount() { return customers.size(); }

    @Override
    public Customer getItem(int position) { return customers.get(position); }

    @Override
    public long getItemId(int position) { return customers.get(position).getId(); }

    private static class ViewHolder {
        View root;
        TextView tvAvatar;
        TextView tvName;
        TextView tvUsername;
        View badgeStatus;
        View dotStatus;
        TextView tvStatus;
        TextView tvPhone;
        TextView tvEmail;
        TextView tvAddress;
        TextView tvOrderCount;
        MaterialButton btnToggleLock;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_customer, parent, false);
            holder = new ViewHolder();
            holder.root = convertView.findViewById(R.id.customer_item_root);
            holder.tvAvatar = convertView.findViewById(R.id.tv_customer_avatar);
            holder.tvName = convertView.findViewById(R.id.tv_customer_name);
            holder.tvUsername = convertView.findViewById(R.id.tv_customer_username);
            holder.badgeStatus = convertView.findViewById(R.id.badge_customer_status);
            holder.dotStatus = convertView.findViewById(R.id.dot_customer_status);
            holder.tvStatus = convertView.findViewById(R.id.tv_customer_status);
            holder.tvPhone = convertView.findViewById(R.id.tv_customer_phone);
            holder.tvEmail = convertView.findViewById(R.id.tv_customer_email);
            holder.tvAddress = convertView.findViewById(R.id.tv_customer_address);
            holder.tvOrderCount = convertView.findViewById(R.id.tv_customer_order_count);
            holder.btnToggleLock = convertView.findViewById(R.id.btn_customer_toggle_lock);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Customer customer = getItem(position);
        holder.tvAvatar.setText(getInitials(customer.getFullName()));
        holder.tvName.setText(customer.getFullName());
        holder.tvUsername.setText("@" + customer.getUsername());

        String phone = customer.getPhone();
        holder.tvPhone.setText(phone == null || phone.trim().isEmpty()
                ? context.getString(R.string.customer_no_phone) : phone);

        String email = customer.getEmail();
        holder.tvEmail.setText(email == null || email.trim().isEmpty()
                ? context.getString(R.string.customer_no_email) : email);

        String address = customer.getAddress();
        holder.tvAddress.setText(address == null || address.trim().isEmpty()
                ? context.getString(R.string.customer_no_address) : address);

        String orderLabel = customer.getTotalSpent() > 0
                ? context.getString(R.string.customer_orders_spent_fmt,
                        customer.getOrderCount(), MoneyFormatter.format(customer.getTotalSpent()))
                : context.getString(R.string.customer_orders_count_fmt, customer.getOrderCount());
        holder.tvOrderCount.setText(orderLabel);

        if (customer.isActive()) {
            holder.badgeStatus.setBackgroundResource(R.drawable.bg_customer_status_active);
            ViewCompat.setBackgroundTintList(holder.dotStatus, ColorStateList.valueOf(COLOR_TEAL));
            holder.tvStatus.setText(R.string.customer_status_active);
            holder.tvStatus.setTextColor(COLOR_TEAL);
            holder.root.setAlpha(1.0f);

            holder.btnToggleLock.setText(R.string.customer_lock_short);
            holder.btnToggleLock.setTextColor(COLOR_ROSE);
            holder.btnToggleLock.setBackgroundTintList(ColorStateList.valueOf(COLOR_ROSE_BG));
            holder.btnToggleLock.setStrokeColor(ColorStateList.valueOf(COLOR_ROSE_STROKE));
        } else {
            holder.badgeStatus.setBackgroundResource(R.drawable.bg_customer_status_locked);
            ViewCompat.setBackgroundTintList(holder.dotStatus, ColorStateList.valueOf(COLOR_ROSE));
            holder.tvStatus.setText(R.string.customer_status_locked);
            holder.tvStatus.setTextColor(COLOR_ROSE);
            holder.root.setAlpha(0.84f);

            holder.btnToggleLock.setText(R.string.customer_unlock_short);
            holder.btnToggleLock.setTextColor(COLOR_TEAL);
            holder.btnToggleLock.setBackgroundTintList(ColorStateList.valueOf(COLOR_TEAL_BG));
            holder.btnToggleLock.setStrokeColor(ColorStateList.valueOf(COLOR_TEAL_STROKE));
        }

        holder.root.setOnClickListener(v -> {
            if (actionListener != null) {
                actionListener.onCustomerClick(customer, position);
            }
        });

        holder.btnToggleLock.setOnClickListener(v -> {
            if (actionListener != null) {
                actionListener.onToggleLock(customer, position);
            }
        });

        return convertView;
    }

    public static String getInitials(String fullName) {
        if (fullName == null) return "KH";
        String trimmed = fullName.trim();
        if (trimmed.isEmpty()) return "KH";
        String[] parts = trimmed.split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.getDefault());
        }
        String first = parts[parts.length - 2].substring(0, 1);
        String second = parts[parts.length - 1].substring(0, 1);
        return (first + second).toUpperCase(Locale.getDefault());
    }
}
