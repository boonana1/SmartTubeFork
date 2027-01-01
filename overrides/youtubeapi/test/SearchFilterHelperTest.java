package com.liskovsoft.youtubeapi.search;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import static com.liskovsoft.mediaserviceinterfaces.data.SearchOptions.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
public class SearchFilterHelperTest {
    @Test
    public void durationAndSortAreEncodedTogether() {
        assertEquals("CAISBBABGAE%3D", SearchFilterHelper.toParams(DURATION_UNDER_4 | SORT_BY_UPLOAD_DATE));
        assertEquals("CAMSBBABGAM%3D", SearchFilterHelper.toParams(DURATION_BETWEEN_4_20 | SORT_BY_VIEW_COUNT));
        assertEquals("CAESBBABGAI%3D", SearchFilterHelper.toParams(DURATION_OVER_20 | SORT_BY_RATING));
    }

    @Test
    public void preservesExistingRequestsAndReset() {
        assertEquals("EgQQARgB", SearchFilterHelper.toParams(DURATION_UNDER_4));
        assertEquals("CAI%3D", SearchFilterHelper.toParams(SORT_BY_UPLOAD_DATE));
        assertEquals("EgYIAxABGAE%3D", SearchFilterHelper.toParams(UPLOAD_DATE_THIS_WEEK | DURATION_UNDER_4));
        assertEquals("EgdAAXAByAEB", SearchFilterHelper.toParams(FEATURE_LIVE | FEATURE_4K | FEATURE_HDR));
        assertNull(SearchFilterHelper.toParams(0));
        assertNull(SearchFilterHelper.toParams(-1));
    }
}
