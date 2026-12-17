package com.ruoyi.contest.review;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ReviewConfigTest {
    @Test
    void trackDimensionsAndFourBandsMatchOfficialTotals() {
        assertEquals(5, ReviewConfig.dimsOf("A").size());
        assertEquals(6, ReviewConfig.dimsOf("B").size());
        assertEquals(100, ReviewConfig.totalMax("A"));
        assertEquals(100, ReviewConfig.totalMax("B"));
        assertEquals(4, ReviewConfig.BAND_LABELS.length);
    }

    @Test
    void bandRangesCoverEveryDimensionWithoutGaps() {
        for (ReviewConfig.Dim dim : ReviewConfig.TRACK_A) {
            var bands = ReviewConfig.bandRanges(dim.max);
            assertEquals(4, bands.size());
            assertEquals(dim.max, bands.get(0)[1]);
            assertEquals(0, bands.get(3)[0]);
            for (int i = 0; i < bands.size() - 1; i++) assertEquals(bands.get(i)[0] - 1, bands.get(i + 1)[1]);
        }
    }
}
