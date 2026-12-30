package com.liskovsoft.smartyoutubetv2.tv.presenter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.liskovsoft.sharedutils.prefs.GlobalPreferences;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview.ComplexImageCardView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class, qualifiers = "vi-rVN-w960dp-h540dp-land-mdpi")
public class VideoCardPresenterTest {
    @Test
    public void wideGapsBecomeCompactSeparators() {
        assertEquals("Tomynnit • 541\u00A0N • 3 tuần trước",
                VideoCardPresenter.compactInfo("Tomynnit  \u00A0  541\u00A0N  \u00A0  3 tuần trước").toString());
        assertNull(VideoCardPresenter.compactInfo(null));
    }

    @Test
    public void shortAndLongTitlesProduceEquallyHighCards() {
        Application app = RuntimeEnvironment.getApplication();
        GlobalPreferences.instance(app);
        ContextThemeWrapper context = new ContextThemeWrapper(app, R.style.App_Theme_DarkGrey_Browse);
        ComplexImageCardView card =
                (ComplexImageCardView) new VideoCardPresenter().onCreateViewHolder(new FrameLayout(context)).view;
        card.setTitleLinesNum(2);
        card.setContentLinesNum(2);
        card.setMainImageDimensions(240, 135);
        card.setTitleText("A");
        card.setContentText("B");
        int shortHeight = measure(card);
        TextView title = card.findViewById(R.id.title_text);
        TextView content = card.findViewById(R.id.content_text);
        assertTrue("The subtitle follows a one-line title", content.getTop() < title.getTop() + 2 * title.getLineHeight());

        card.setTitleText("Bị Bạn Gái Chia Tay, Anh Thức Tỉnh Hệ Thống Nướng Thịt Khiến Khách Xếp Hàng Dài");
        card.setContentText("Bảng Xếp Hạng Âm Nhạc • 17 N lượt xem • 20 giờ trước và còn rất nhiều chữ khác nữa");
        assertEquals(shortHeight, measure(card), 1);
    }

    private static int measure(View view) {
        int unspecified = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        view.measure(unspecified, unspecified);
        view.layout(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight());
        return view.getMeasuredHeight();
    }
}
