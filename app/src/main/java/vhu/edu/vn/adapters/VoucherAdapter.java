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

import com.google.android.material.button.MaterialButton;

import java.util.List;

import vhu.edu.vn.R;
import vhu.edu.vn.domain.VoucherRules;
import vhu.edu.vn.models.Voucher;
import vhu.edu.vn.utils.MoneyFormatter;

public class VoucherAdapter extends BaseAdapter {
    private final Context context;
    private final List<Voucher> vouchers;
    private final boolean isAdmin;
    private OnVoucherActionListener listener;

    public interface OnVoucherActionListener {
        void onUseVoucher(Voucher voucher);
        void onToggleActive(Voucher voucher, boolean active);
        void onMenuClick(Voucher voucher, View anchor);
    }

    public VoucherAdapter(Context context, List<Voucher> vouchers, boolean isAdmin) {
        this.context = context;
        this.vouchers = vouchers;
        this.isAdmin = isAdmin;
    }

    public void setOnVoucherActionListener(OnVoucherActionListener listener) {
        this.listener = listener;
    }

    @Override
    public int getCount() {
        return vouchers.size();
    }

    @Override
    public Voucher getItem(int position) {
        return vouchers.get(position);
    }

    @Override
    public long getItemId(int position) {
        return vouchers.get(position).getId();
    }

    private static class ViewHolder {
        View root;
        TextView tvDiscountBadge, tvCode, tvTitle, tvDesc, tvCondition, tvStatusLabel;
        ImageView btnMenu;
        SwitchCompat swActive;
        MaterialButton btnUse;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder h;
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_voucher, parent, false);
            h = new ViewHolder();
            h.root = convertView.findViewById(R.id.voucher_card_root);
            h.tvDiscountBadge = convertView.findViewById(R.id.tv_voucher_discount_badge);
            h.tvCode = convertView.findViewById(R.id.tv_voucher_code);
            h.tvTitle = convertView.findViewById(R.id.tv_voucher_title);
            h.tvDesc = convertView.findViewById(R.id.tv_voucher_desc);
            h.tvCondition = convertView.findViewById(R.id.tv_voucher_condition);
            h.tvStatusLabel = convertView.findViewById(R.id.tv_voucher_status_label);
            h.btnMenu = convertView.findViewById(R.id.btn_voucher_menu);
            h.swActive = convertView.findViewById(R.id.sw_voucher_active);
            h.btnUse = convertView.findViewById(R.id.btn_use_voucher);
            convertView.setTag(h);
        } else {
            h = (ViewHolder) convertView.getTag();
        }

        Voucher v = getItem(position);
        h.tvDiscountBadge.setText(VoucherRules.formatDiscountBadge(v));
        h.tvCode.setText(v.getCode());
        h.tvTitle.setText(v.getTitle());

        String desc = v.getDescription();
        if (desc.isEmpty()) {
            desc = v.isPercent() && v.getMaxDiscount() > 0
                    ? context.getString(R.string.voucher_default_desc_max_fmt, MoneyFormatter.format(v.getMaxDiscount()))
                    : context.getString(R.string.voucher_default_desc);
        }
        h.tvDesc.setText(desc);

        StringBuilder cond = new StringBuilder();
        cond.append(v.getMinOrderAmount() > 0
                ? context.getString(R.string.voucher_cond_min_fmt, MoneyFormatter.format(v.getMinOrderAmount()))
                : context.getString(R.string.voucher_cond_all));
        if (v.isPercent() && v.getMaxDiscount() > 0) {
            cond.append(context.getString(R.string.voucher_cond_max_fmt, MoneyFormatter.format(v.getMaxDiscount())));
        }
        cond.append(" · ");
        if (v.getUsageLimit() > 0) {
            cond.append(context.getString(R.string.voucher_used_limit_fmt, v.getUsedCount(), v.getUsageLimit()));
        } else {
            cond.append(context.getString(R.string.voucher_used_unlim_fmt, v.getUsedCount()));
        }
        h.tvCondition.setText(cond.toString());

        boolean usable = v.isActive() && v.hasRemainingUses();
        h.root.setAlpha(usable ? 1.0f : 0.65f);

        if (isAdmin) {
            h.btnMenu.setVisibility(View.VISIBLE);
            h.swActive.setVisibility(View.VISIBLE);
            h.btnUse.setVisibility(View.GONE);

            h.swActive.setOnCheckedChangeListener(null);
            h.swActive.setChecked(v.isActive());
            if (!v.hasRemainingUses()) {
                h.tvStatusLabel.setText(R.string.voucher_status_out);
                h.tvStatusLabel.setTextColor(Color.parseColor("#FFB84053"));
            } else if (v.isActive()) {
                h.tvStatusLabel.setText(R.string.voucher_status_active);
                h.tvStatusLabel.setTextColor(Color.parseColor("#FF087F90"));
            } else {
                h.tvStatusLabel.setText(R.string.voucher_status_paused);
                h.tvStatusLabel.setTextColor(Color.parseColor("#FF667B84"));
            }

            h.swActive.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (listener != null) listener.onToggleActive(v, isChecked);
            });
            h.btnMenu.setOnClickListener(view -> {
                if (listener != null) listener.onMenuClick(v, view);
            });
            h.root.setOnClickListener(view -> {
                if (listener != null) listener.onMenuClick(v, view);
            });
        } else {
            h.btnMenu.setVisibility(View.GONE);
            h.swActive.setVisibility(View.GONE);
            h.btnUse.setVisibility(View.VISIBLE);
            h.btnUse.setEnabled(usable);
            h.btnUse.setText(usable ? R.string.voucher_btn_use : R.string.voucher_btn_out);
            h.tvStatusLabel.setText(usable ? R.string.voucher_status_ready : R.string.voucher_status_out);
            h.tvStatusLabel.setTextColor(Color.parseColor(usable ? "#FF087F90" : "#FFB84053"));

            h.btnUse.setOnClickListener(view -> {
                if (listener != null && usable) listener.onUseVoucher(v);
            });
            h.root.setOnClickListener(view -> {
                if (listener != null && usable) listener.onUseVoucher(v);
            });
        }

        return convertView;
    }
}
