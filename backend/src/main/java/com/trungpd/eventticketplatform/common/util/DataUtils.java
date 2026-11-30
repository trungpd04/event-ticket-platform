package com.trungpd.eventticketplatform.common.util;

import java.util.Collection;
import java.util.Map;

/**
 * Các hàm xử lý dữ liệu nhỏ, không phụ thuộc Spring và không chứa business rule.
 */
public final class DataUtils {

    private DataUtils() {
        throw new UnsupportedOperationException("Utility class");
    }

    public static <T> T defaultIfNull(T value, T defaultValue) {
        return value != null ? value : defaultValue;
    }

    public static boolean isNull(Object value) {
        return value == null;
    }

    public static boolean isNotNull(Object value) {
        return value != null;
    }

    public static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public static boolean isNotBlank(String value) {
        return !isBlank(value);
    }

    public static boolean isEmpty(Collection<?> value) {
        return value == null || value.isEmpty();
    }

    public static boolean isEmpty(Map<?, ?> value) {
        return value == null || value.isEmpty();
    }

    public static int configInt(String value, int defaultValue) {
        if (isBlank(value)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            return defaultValue;
        }
    }

    public static int configInt(Integer value, int defaultValue) {
        return defaultIfNull(value, defaultValue);
    }

    public static long configLong(String value, long defaultValue) {
        if (isBlank(value)) {
            return defaultValue;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException exception) {
            return defaultValue;
        }
    }

    public static long configLong(Long value, long defaultValue) {
        return defaultIfNull(value, defaultValue);
    }
}
