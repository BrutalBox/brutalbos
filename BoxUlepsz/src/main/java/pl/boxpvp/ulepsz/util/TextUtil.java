package pl.boxpvp.ulepsz.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class TextUtil {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final DecimalFormat MONEY_FORMAT;

    static {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        symbols.setGroupingSeparator(' ');
        MONEY_FORMAT = new DecimalFormat("#,##0", symbols);
    }

    private TextUtil() {
    }

    public static Component mm(String raw) {
        if (raw == null || raw.isEmpty()) {
            return Component.empty();
        }
        return MM.deserialize(raw).decoration(TextDecoration.ITALIC, false);
    }

    public static String formatMoney(double amount, String symbol) {
        return symbol + MONEY_FORMAT.format(Math.max(0, Math.round(amount)));
    }
}
