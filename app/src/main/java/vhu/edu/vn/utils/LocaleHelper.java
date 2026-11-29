package vhu.edu.vn.utils;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.LocaleList;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import vhu.edu.vn.R;
import vhu.edu.vn.models.Order;

public final class LocaleHelper {
    public static final String LANG_VI = "vi";
    public static final String LANG_EN = "en";
    public static final String LANG_JA = "ja";

    private static final String PREF_NAME = "MilkTeaLocalePrefs";
    private static final String KEY_LANGUAGE = "app_language";

    private static final Map<String, String[]> CATEGORY_TRANSLATIONS = new HashMap<>();
    private static final Map<String, String[]> TOPPING_TRANSLATIONS = new HashMap<>();
    private static final Map<String, String[]> DRINK_NAME_TRANSLATIONS = new HashMap<>();
    private static final Map<String, String[]> DRINK_DESC_TRANSLATIONS = new HashMap<>();

    static {
        // [0] = en, [1] = ja
        CATEGORY_TRANSLATIONS.put("Trà sữa", new String[]{"Milk Tea", "ミルクティー"});
        CATEGORY_TRANSLATIONS.put("Trà trái cây", new String[]{"Fruit Tea", "フルーツティー"});
        CATEGORY_TRANSLATIONS.put("Cà phê", new String[]{"Coffee", "コーヒー"});
        CATEGORY_TRANSLATIONS.put("Đá xay", new String[]{"Ice Blended", "フローズン"});
        CATEGORY_TRANSLATIONS.put("Topping & Ăn vặt", new String[]{"Toppings & Snacks", "トッピング＆軽食"});

        TOPPING_TRANSLATIONS.put("Trân châu đen", new String[]{"Black Boba", "ブラックタピオカ"});
        TOPPING_TRANSLATIONS.put("Trân châu trắng", new String[]{"White Boba", "ホワイトタピオカ"});
        TOPPING_TRANSLATIONS.put("Thạch trái cây", new String[]{"Fruit Jelly", "フルーツゼリー"});
        TOPPING_TRANSLATIONS.put("Pudding trứng", new String[]{"Egg Pudding", "エッグプリン"});
        TOPPING_TRANSLATIONS.put("Kem cheese", new String[]{"Cheese Foam", "チーズフォーム"});
        TOPPING_TRANSLATIONS.put("Thạch nha đam", new String[]{"Aloe Jelly", "アロエゼリー"});

        DRINK_NAME_TRANSLATIONS.put("Trà sữa trân châu", new String[]{"Pearl Milk Tea", "タピオカミルクティー"});
        DRINK_NAME_TRANSLATIONS.put("Trà sữa truyền thống", new String[]{"Classic Milk Tea", "クラシックミルクティー"});
        DRINK_NAME_TRANSLATIONS.put("Trà sữa nướng trân châu", new String[]{"Roasted Pearl Milk Tea", "焙煎タピオカミルクティー"});
        DRINK_NAME_TRANSLATIONS.put("Trà sữa khoai môn", new String[]{"Taro Milk Tea", "タロミルクティー"});
        DRINK_NAME_TRANSLATIONS.put("Trà sữa Macchiato", new String[]{"Macchiato Milk Tea", "マキアートミルクティー"});
        DRINK_NAME_TRANSLATIONS.put("Trà sữa Socola đậm vị", new String[]{"Rich Chocolate Milk Tea", "濃厚チョコミルクティー"});
        DRINK_NAME_TRANSLATIONS.put("Trà sữa Thái xanh", new String[]{"Thai Green Milk Tea", "タイグリーンミルクティー"});
        DRINK_NAME_TRANSLATIONS.put("Trà sữa Hoàng Gia Earl Grey", new String[]{"Royal Earl Grey Milk Tea", "ロイヤルアールグレイミルクティー"});
        DRINK_NAME_TRANSLATIONS.put("Trà sữa Hokkaido Caramel", new String[]{"Hokkaido Caramel Milk Tea", "北海道キャラメルミルクティー"});
        DRINK_NAME_TRANSLATIONS.put("Matcha sữa kem béo", new String[]{"Creamy Matcha Latte", "クリーミー抹茶ラテ"});
        DRINK_NAME_TRANSLATIONS.put("Trà sữa Oolong nướng", new String[]{"Roasted Oolong Milk Tea", "焙煎ウーロンミルクティー"});
        DRINK_NAME_TRANSLATIONS.put("Trà đào cam sả", new String[]{"Peach Orange Lemongrass Tea", "ピーチオレンジレモングラスティー"});
        DRINK_NAME_TRANSLATIONS.put("Trà sen vàng", new String[]{"Golden Lotus Tea", "ゴールデンロータスティー"});
        DRINK_NAME_TRANSLATIONS.put("Trà chanh dây Kiwi nhiệt đới", new String[]{"Tropical Passion Kiwi Tea", "パッションキウイティー"});
        DRINK_NAME_TRANSLATIONS.put("Trà bưởi hồng vải thiều", new String[]{"Pink Pomelo Lychee Tea", "ピンクポメロライチティー"});
        DRINK_NAME_TRANSLATIONS.put("Cà phê muối", new String[]{"Salted Cream Coffee", "塩クリームコーヒー"});
        DRINK_NAME_TRANSLATIONS.put("Cà phê muối trân châu", new String[]{"Salted Coffee with Boba", "タピオカ塩コーヒー"});
        DRINK_NAME_TRANSLATIONS.put("Bạc xỉu ba tầng", new String[]{"Three-Layer Milk Coffee", "3層ミルクコーヒー"});
        DRINK_NAME_TRANSLATIONS.put("Matcha đá xay", new String[]{"Matcha Ice Blended", "抹茶フラッペ"});
        DRINK_NAME_TRANSLATIONS.put("Bánh Macaron Pastel (Set 3 cái)", new String[]{"Pastel Macarons (Set of 3)", "パステルマカロン（3個セット）"});
        DRINK_NAME_TRANSLATIONS.put("Bánh Souffle Pancake Nhật Bản", new String[]{"Japanese Souffle Pancake", "ふわとろスフレパンケーキ"});
        DRINK_NAME_TRANSLATIONS.put("Bánh Croissant Bơ Pháp", new String[]{"French Butter Croissant", "発酵バタークロワッサン"});
        DRINK_NAME_TRANSLATIONS.put("Bánh Tart trứng Bồ Đào Nha", new String[]{"Portuguese Egg Tart", "ポルトガル風エッグタルト"});
        DRINK_NAME_TRANSLATIONS.put("Combo Bánh ngọt & Tart trứng", new String[]{"Pastry & Egg Tart Combo", "焼き菓子＆エッグタルトセット"});
        DRINK_NAME_TRANSLATIONS.put("Bánh tráng phơi sương", new String[]{"Dew-Dried Rice Paper Snack", "ライスペーパースナック"});

        DRINK_DESC_TRANSLATIONS.put("Trà đen thơm • sữa béo dịu • trân châu đường đen dẻo",
                new String[]{"Fragrant black tea • silky milk • chewy brown sugar boba", "香り高い紅茶・まろやかミルク・もちもち黒糖タピオカ"});
        DRINK_DESC_TRANSLATIONS.put("Trà đen ủ đậm đà kết hợp sữa tươi béo ngậy thơm ngon",
                new String[]{"Richly brewed black tea blended with creamy fresh milk", "濃厚に抽出した紅茶とコクのあるフレッシュミルク"});
        DRINK_DESC_TRANSLATIONS.put("Vị trà nướng thơm lừng quyện cùng trân châu dẻo quánh",
                new String[]{"Aromatic roasted tea paired with chewy pearls", "香ばしい焙煎茶ともちもちタピオカのハーモニー"});
        DRINK_DESC_TRANSLATIONS.put("Vị khoai môn ngọt bùi thơm béo quyến rũ ngây ngất",
                new String[]{"Sweet, nutty and creamy taro milk tea", "甘くてコクのある魅惑のタロ芋フレーバー"});
        DRINK_DESC_TRANSLATIONS.put("Lớp kem phô mai Macchiato béo ngậy phủ trên nền trà thơm",
                new String[]{"Velvety cheese macchiato foam over fragrant tea", "香り高いお茶に濃厚チーズフォームをトッピング"});
        DRINK_DESC_TRANSLATIONS.put("Socola nguyên chất kết hợp trà sữa béo thanh đậm đà",
                new String[]{"Pure rich chocolate blended with smooth milk tea", "純チョコレートとすっきりミルクティーの絶妙ブレンド"});
        DRINK_DESC_TRANSLATIONS.put("Trà Thái xanh thơm mát thanh khiết mát lạnh ngất ngây",
                new String[]{"Refreshing and aromatic Thai green milk tea", "爽やかで香り高いタイグリーンミルクティー"});
        DRINK_DESC_TRANSLATIONS.put("Trà Earl Grey cao cấp ủ chuẩn phong cách Hoàng Gia Anh",
                new String[]{"Premium Royal British style Earl Grey milk tea", "英国王室スタイルの上質なアールグレイミルクティー"});
        DRINK_DESC_TRANSLATIONS.put("Sốt Caramel Nhật Bản ngọt ngào quyến rũ béo bùi",
                new String[]{"Sweet and rich Japanese Hokkaido caramel flavor", "甘く香ばしい北海道キャラメルソースの味わい"});
        DRINK_DESC_TRANSLATIONS.put("Matcha Uji Nhật Bản • sữa tươi béo thơm • kem cheese mặn",
                new String[]{"Uji matcha • fresh creamy milk • savory cheese foam", "宇治抹茶・濃厚ミルク・ほのかな塩チーズフォーム"});
        DRINK_DESC_TRANSLATIONS.put("Oolong rang khói thơm đậm đà kết hợp sữa tươi thanh mát",
                new String[]{"Smoky roasted oolong tea with refreshing fresh milk", "香ばしい焙煎ウーロン茶とさっぱりミルク"});
        DRINK_DESC_TRANSLATIONS.put("Trà đen hảo hạng ướp hương đào thơm mát • sả tươi • cam sành",
                new String[]{"Fine black tea infused with peach • fresh lemongrass • orange", "香り高い紅茶にピーチ・レモングラス・オレンジをプラス"});
        DRINK_DESC_TRANSLATIONS.put("Hạt sen tươi bùi béo kết hợp củ năng giòn và trà ô long thanh dịu",
                new String[]{"Tender lotus seeds, crunchy water chestnuts and light oolong", "蓮の実とくわいの食感を楽しむ上品なウーロン茶"});
        DRINK_DESC_TRANSLATIONS.put("Vị chanh dây tươi mát hòa quyện mứt Kiwi mọng nước",
                new String[]{"Zesty passion fruit blended with juicy kiwi puree", "爽やかなパッションフルーツとジューシーなキウイ"});
        DRINK_DESC_TRANSLATIONS.put("Trà nhài thanh nhẹ kết hợp tép bưởi hồng & vải thiều tươi",
                new String[]{"Delicate jasmine tea with pink pomelo pulp & fresh lychee", "上品なジャスミン茶にピンクポメロとライチ果肉"});
        DRINK_DESC_TRANSLATIONS.put("Phin cà phê đậm đà hòa quyện lớp kem sữa muối biển béo ngậy",
                new String[]{"Bold Vietnamese phin coffee topped with sea-salt cream", "濃厚なベトナムコーヒーに海塩クリームをトッピング"});
        DRINK_DESC_TRANSLATIONS.put("Cà phê phin đậm đà phủ kem muối mặn béo & trân châu dẻo",
                new String[]{"Bold phin coffee with salted cream foam & chewy pearls", "濃厚コーヒーに塩クリームともちもちタピオカ"});
        DRINK_DESC_TRANSLATIONS.put("Sữa tươi béo ngọt, sữa đặc và lớp cà phê nguyên chất nồng nàn",
                new String[]{"Layered fresh milk, condensed milk and aromatic coffee", "フレッシュミルク・練乳・香り高いコーヒーの3層仕立て"});
        DRINK_DESC_TRANSLATIONS.put("Matcha tuyết nhuyễn mịn mát lạnh phủ kem bông vani thơm lừng",
                new String[]{"Smooth iced matcha frappe topped with vanilla whipped cream", "なめらかな抹茶フローズンにバニラホイップ添え"});
        DRINK_DESC_TRANSLATIONS.put("Bánh Macaron Pháp giòn xốp nhân kem tươi ngọt dịu mát",
                new String[]{"Crisp French macarons filled with delicate sweet cream", "サクふわ食感のフランス風マカロン＆軽やかクリーム"});
        DRINK_DESC_TRANSLATIONS.put("Bánh Pancake bông xốp phủ bơ chảy & mật ong thơm ngọt",
                new String[]{"Fluffy souffle pancake drizzled with butter & honey", "とろけるバターと蜂蜜が香るふわふわパンケーキ"});
        DRINK_DESC_TRANSLATIONS.put("Bánh sừng bò ngàn lớp thơm lừng hương bơ nhập khẩu",
                new String[]{"Flaky thousand-layer croissant with rich imported butter", "輸入バター香るサクサクの本格クロワッサン"});
        DRINK_DESC_TRANSLATIONS.put("Vỏ bánh giòn rụm nhân kem trứng béo ngậy nướng xém vàng",
                new String[]{"Crisp flaky crust with caramelized rich egg custard", "サクサク生地にとろけるカスタードの焼きエッグタルト"});
        DRINK_DESC_TRANSLATIONS.put("Khay bánh nướng tổng hợp giòn thơm thưởng thức cùng trà",
                new String[]{"Assorted freshly baked pastry tray perfect with tea", "お茶にぴったりの焼きたてスイーツ詰め合わせ"});
        DRINK_DESC_TRANSLATIONS.put("Bánh tráng dẻo Trảng Bàng cuốn bơ béo, hành phi và muối tôm",
                new String[]{"Chewy rice paper rolled with butter, crispy shallots & chili salt", "もちもちライスペーパーにバター・揚げねぎ・エビ塩"});
    }

    private LocaleHelper() {}

    public static String normalizeLanguage(String lang) {
        if (LANG_EN.equalsIgnoreCase(lang)) return LANG_EN;
        if (LANG_JA.equalsIgnoreCase(lang)) return LANG_JA;
        return LANG_VI;
    }

    public static String getLanguage(Context context) {
        if (context == null) return LANG_VI;
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return normalizeLanguage(prefs.getString(KEY_LANGUAGE, LANG_VI));
    }

    public static void setLanguage(Context context, String lang) {
        if (context == null) return;
        String normalized = normalizeLanguage(lang);
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_LANGUAGE, normalized).apply();
        Locale locale = toLocale(normalized);
        Locale.setDefault(locale);
    }

    public static Locale toLocale(String lang) {
        String normalized = normalizeLanguage(lang);
        if (LANG_EN.equals(normalized)) return Locale.ENGLISH;
        if (LANG_JA.equals(normalized)) return Locale.JAPANESE;
        return Locale.forLanguageTag("vi");
    }

    public static Context wrap(Context base) {
        if (base == null) return null;
        String lang = getLanguage(base);
        Locale locale = toLocale(lang);
        Locale.setDefault(locale);
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLocale(locale);
        config.setLocales(new LocaleList(locale));
        return base.createConfigurationContext(config);
    }

    public static void applyToApplication(Context appContext) {
        if (appContext == null) return;
        String lang = getLanguage(appContext);
        Locale locale = toLocale(lang);
        Locale.setDefault(locale);
        Configuration config = new Configuration(appContext.getResources().getConfiguration());
        config.setLocale(locale);
        config.setLocales(new LocaleList(locale));
        appContext.getResources().updateConfiguration(config, appContext.getResources().getDisplayMetrics());
    }

    public static String getLanguageDisplayName(Context context, String lang) {
        String normalized = normalizeLanguage(lang);
        if (LANG_EN.equals(normalized)) return context.getString(R.string.language_english);
        if (LANG_JA.equals(normalized)) return context.getString(R.string.language_japanese);
        return context.getString(R.string.language_vietnamese);
    }

    public static void showLanguageDialog(Activity activity) {
        if (activity == null || activity.isFinishing()) return;
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_language_picker, null);
        String current = getLanguage(activity);

        View rowVi = view.findViewById(R.id.option_lang_vi);
        View rowEn = view.findViewById(R.id.option_lang_en);
        View rowJa = view.findViewById(R.id.option_lang_ja);
        ImageView checkVi = view.findViewById(R.id.iv_lang_vi_check);
        ImageView checkEn = view.findViewById(R.id.iv_lang_en_check);
        ImageView checkJa = view.findViewById(R.id.iv_lang_ja_check);
        TextView labelVi = view.findViewById(R.id.tv_lang_vi_label);
        TextView labelEn = view.findViewById(R.id.tv_lang_en_label);
        TextView labelJa = view.findViewById(R.id.tv_lang_ja_label);
        View btnClose = view.findViewById(R.id.btn_language_close);

        styleOption(activity, rowVi, labelVi, checkVi, LANG_VI.equals(current));
        styleOption(activity, rowEn, labelEn, checkEn, LANG_EN.equals(current));
        styleOption(activity, rowJa, labelJa, checkJa, LANG_JA.equals(current));

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(view)
                .create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().getAttributes().windowAnimations = android.R.style.Animation_Dialog;
        }
        dialog.show();
        DialogHelper.applyCompactDialogWidth(dialog, activity, 300);

        View.OnClickListener pick = v -> {
            String chosen = LANG_VI;
            if (v.getId() == R.id.option_lang_en) chosen = LANG_EN;
            else if (v.getId() == R.id.option_lang_ja) chosen = LANG_JA;
            dialog.dismiss();
            if (!chosen.equals(current)) {
                setLanguage(activity, chosen);
                applyToApplication(activity.getApplicationContext());
                activity.recreate();
            }
        };

        rowVi.setOnClickListener(pick);
        rowEn.setOnClickListener(pick);
        rowJa.setOnClickListener(pick);
        if (btnClose != null) btnClose.setOnClickListener(v -> dialog.dismiss());
    }

    private static void styleOption(Context ctx, View row, TextView label, ImageView check, boolean selected) {
        if (selected) {
            row.setBackgroundResource(R.drawable.bg_badge_teal);
            label.setTextColor(Color.parseColor("#FF087F90"));
            check.setVisibility(View.VISIBLE);
        } else {
            row.setBackgroundResource(R.drawable.bg_rounded_input);
            label.setTextColor(ctx.getColor(R.color.color_24_47_56));
            check.setVisibility(View.GONE);
        }
    }

    public static String translateCategory(Context context, String rawName) {
        return lookup(context, rawName, CATEGORY_TRANSLATIONS);
    }

    public static String translateTopping(Context context, String rawName) {
        return lookup(context, rawName, TOPPING_TRANSLATIONS);
    }

    public static String translateDrinkName(Context context, String rawName) {
        return lookup(context, rawName, DRINK_NAME_TRANSLATIONS);
    }

    public static String translateDrinkDesc(Context context, String rawDesc) {
        return lookup(context, rawDesc, DRINK_DESC_TRANSLATIONS);
    }

    public static String translateToppingSummary(Context context, String summary) {
        if (summary == null || summary.trim().isEmpty()) return "";
        if (LANG_VI.equals(getLanguage(context))) return summary;
        String[] parts = summary.split(",");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i].trim();
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append(", ");
            int parenIdx = part.indexOf(" (");
            if (parenIdx > 0) {
                String namePart = part.substring(0, parenIdx).trim();
                String suffixPart = part.substring(parenIdx);
                sb.append(translateTopping(context, namePart)).append(suffixPart);
            } else {
                sb.append(translateTopping(context, part));
            }
        }
        return sb.toString();
    }

    private static String lookup(Context context, String raw, Map<String, String[]> table) {
        if (raw == null) return "";
        String lang = getLanguage(context);
        if (LANG_VI.equals(lang)) return raw;
        String[] pair = table.get(raw);
        if (pair == null) return raw;
        return LANG_EN.equals(lang) ? pair[0] : pair[1];
    }

    public static String orderStatusText(Context context, Order order) {
        if (order == null) return "";
        return orderStatusText(context, order.getStatus(), order.getDeliveryMethod());
    }

    public static String orderStatusText(Context context, int status, String deliveryMethod) {
        switch (status) {
            case Order.STATUS_PENDING:
                return context.getString(R.string.order_status_pending);
            case Order.STATUS_PREPARING:
                return context.getString(R.string.order_status_preparing);
            case Order.STATUS_DELIVERING:
                return Order.DELIVERY.equals(deliveryMethod)
                        ? context.getString(R.string.order_status_delivering)
                        : context.getString(R.string.order_status_ready_pickup);
            case Order.STATUS_COMPLETED:
                return context.getString(R.string.order_status_completed);
            case Order.STATUS_CANCELLED:
                return context.getString(R.string.order_status_cancelled);
            default:
                return context.getString(R.string.order_status_unknown);
        }
    }

    public static String paymentMethodText(Context context, String paymentMethod) {
        return Order.TRANSFER.equals(paymentMethod)
                ? context.getString(R.string.payment_method_transfer)
                : context.getString(R.string.payment_method_cash);
    }

    public static String paymentStatusText(Context context, Order order) {
        if (order == null) return context.getString(R.string.payment_status_unpaid);
        switch (order.getPaymentStatus()) {
            case Order.REPORTED:
                return context.getString(R.string.payment_status_reported);
            case Order.PAID:
                return Order.TRANSFER.equals(order.getPaymentMethod())
                        ? context.getString(R.string.payment_status_paid_transfer)
                        : context.getString(R.string.payment_status_paid_cash);
            case Order.REFUNDED:
                return context.getString(R.string.payment_status_refunded);
            default:
                return context.getString(R.string.payment_status_unpaid);
        }
    }
}
