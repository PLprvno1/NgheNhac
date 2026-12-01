package com.example.nghenhac.ui.player;

import org.junit.Test;
import static org.junit.Assert.*;

public final class ArtworkPaletteTest {
    @Test public void graysBlackAndTransparencyFallBack() {
        assertNull(ArtworkPalette.extract(new int[]{0xff010203, 0xffcccccc, 0x00550000, 0xffffffff}));
    }

    @Test public void derivesRepresentativeArtColorAndBoundsCache() {
        var warm = ArtworkPalette.extract(new int[]{0xffad4020, 0xffad4020, 0xff507073});
        var cool = ArtworkPalette.extract(new int[]{0xff2030a0, 0xff2030a0});
        assertEquals(0xffad4020, warm.dominant);
        assertEquals(0xff507073, warm.muted);
        assertEquals(0xff2030a0, cool.darkVibrant);
        var cache = new ArtworkPalette.Cache(2);
        cache.put("warm", warm);
        cache.put("cool", cool);
        assertSame(warm, cache.get("warm"));
        cache.put("other", cool);
        assertNull(cache.get("cool"));
        assertSame(warm, cache.get("warm"));
    }
}
