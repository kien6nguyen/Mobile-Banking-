package com.kiennguyen.vinabank.utils;

public class StringUtils {

    /**
     * Formats a string to Title Case (e.g., "NGUYEN VAN A" -> "Nguyen Van A").
     * Handles multiple spaces and null/empty strings.
     */
    public static String formatToTitleCase(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        
        // Handle special cases
        if (input.equalsIgnoreCase("Khách hàng")) return "Khách hàng";

        String[] words = input.toLowerCase().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String word : words) {
            if (word.length() > 0) {
                sb.append(Character.toUpperCase(word.charAt(0)))
                  .append(word.substring(1))
                  .append(" ");
            }
        }
        return sb.toString().trim();
    }
}
