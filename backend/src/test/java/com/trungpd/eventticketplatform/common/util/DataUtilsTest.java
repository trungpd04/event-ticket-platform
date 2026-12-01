package com.trungpd.eventticketplatform.common.util;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataUtilsTest {

    @Test
    void configInt_shouldUseDefaultForNullBlankOrInvalidValue() {
        assertEquals(5, DataUtils.configInt((String) null, 5));
        assertEquals(5, DataUtils.configInt("  ", 5));
        assertEquals(5, DataUtils.configInt("invalid", 5));
        assertEquals(10, DataUtils.configInt(" 10 ", 5));
    }

    @Test
    void configLong_shouldUseDefaultForNullBlankOrInvalidValue() {
        assertEquals(14L, DataUtils.configLong((String) null, 14L));
        assertEquals(14L, DataUtils.configLong("invalid", 14L));
        assertEquals(20L, DataUtils.configLong(" 20 ", 14L));
    }

    @Test
    void nullAndEmptyHelpers_shouldHandleNullSafely() {
        assertTrue(DataUtils.isNull(null));
        assertFalse(DataUtils.isNotNull(null));
        assertTrue(DataUtils.isBlank(null));
        assertTrue(DataUtils.isEmpty((List<?>) null));
        assertTrue(DataUtils.isEmpty(List.of()));
        assertTrue(DataUtils.isEmpty((Map<?, ?>) null));
        assertFalse(DataUtils.isEmpty(Map.of("key", "value")));
        assertEquals("fallback", DataUtils.defaultIfNull(null, "fallback"));
    }
}
