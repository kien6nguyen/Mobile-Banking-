package com.kiennguyen.vinabank.utils;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class CurrencyUtils {

    public static String formatCurrency(double amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.getDefault());
        symbols.setGroupingSeparator('.');
        DecimalFormat formatter = new DecimalFormat("#,###", symbols);
        return formatter.format(amount) + " VND";
    }

    public static String formatCurrencyPlain(double amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.getDefault());
        symbols.setGroupingSeparator('.');
        DecimalFormat formatter = new DecimalFormat("#,###", symbols);
        return formatter.format(amount);
    }

    public static String convertToVietnameseWords(long number) {
        if (number == 0) return "Không";
        String[] units = {"", "ngàn", "triệu", "tỷ", "ngàn tỷ", "triệu tỷ"};
        String[] digits = {"không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín"};
        
        StringBuilder result = new StringBuilder();
        int unitIndex = 0;
        
        while (number > 0) {
            int part = (int) (number % 1000);
            if (part > 0) {
                String partStr = formatThreeDigits(part, digits);
                result.insert(0, partStr + " " + units[unitIndex] + " ");
            }
            number /= 1000;
            unitIndex++;
        }
        
        String finalOutput = result.toString().trim().replaceAll("\\s+", " ");
        if (finalOutput.isEmpty()) return "";
        return finalOutput.substring(0, 1).toUpperCase() + finalOutput.substring(1);
    }

    private static String formatThreeDigits(int number, String[] digits) {
        int h = number / 100;
        int t = (number % 100) / 10;
        int u = number % 10;
        
        StringBuilder sb = new StringBuilder();
        if (h > 0) {
            sb.append(digits[h]).append(" trăm ");
        }
        
        if (t > 1) {
            sb.append(digits[t]).append(" mươi ");
            if (u == 1) sb.append("mốt");
            else if (u == 5) sb.append("lăm");
            else if (u > 0) sb.append(digits[u]);
        } else if (t == 1) {
            sb.append("mười ");
            if (u == 5) sb.append("lăm");
            else if (u > 0) sb.append(digits[u]);
        } else if (h > 0 && u > 0) {
            sb.append("lẻ ").append(digits[u]);
        } else if (u > 0) {
            sb.append(digits[u]);
        }
        
        return sb.toString();
    }
}
