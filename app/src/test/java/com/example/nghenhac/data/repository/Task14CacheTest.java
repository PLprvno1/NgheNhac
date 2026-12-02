package com.example.nghenhac.data.repository;

import org.junit.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.*;

public class Task14CacheTest {
    @Test public void expiryAndLruAreDeterministic() {
        AtomicLong time = new AtomicLong();
        ExpiringLru<String, String> cache = new ExpiringLru<>(2, time::get);
        cache.put("video:page1", "a", 100);
        cache.put("channel:page1", "b", 100);
        assertEquals("a", cache.get("video:page1"));
        cache.put("video:page2", "c", 100);
        assertNull(cache.get("channel:page1"));
        time.set(100);
        assertNull(cache.get("video:page1"));
        assertNull(cache.get("video:page2"));
    }

    @Test public void foldsVietnameseUnicodeAndMultipleWhitespace() {
        assertEquals("dem mua", SearchText.local("  ĐÊM\u00a0  MU\u0301A\u2003"));
        assertEquals("Nơi này", SearchText.query("  No\u031bi\t  này "));
    }
}
