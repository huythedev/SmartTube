package com.liskovsoft.smartyoutubetv2.tv;

import static org.junit.Assert.*;

import android.app.Application;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.PageRow;
import androidx.leanback.widget.Presenter;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.prefs.GlobalPreferences;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.service.SidebarService;
import com.liskovsoft.smartyoutubetv2.common.prefs.AppPrefs;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.presenter.IconHeaderItemPresenter;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class, qualifiers = "vi-rVN-w960dp-h540dp-land-mdpi")
public class FamilyBrowseTest {
    @Test
    public void pairingIsNearHomeAndCanBeRemovedAfterMigration() {
        Application app = RuntimeEnvironment.getApplication();
        GlobalPreferences.instance(app);
        SidebarService sidebar = SidebarService.instance(app);
        assertEquals(0, sidebar.getSectionIndex(MediaGroup.TYPE_HOME));
        assertEquals(1, sidebar.getSectionIndex(MediaGroup.TYPE_KIDS_HOME));
        assertEquals(2, sidebar.getSectionIndex(SidebarService.SECTION_PAIR_PHONE));

        sidebar.enableSection(SidebarService.SECTION_PAIR_PHONE, false);
        AppPrefs prefs = AppPrefs.instance(app);
        String[] data = Helpers.splitData(prefs.getSidebarData());
        prefs.setSidebarData(Helpers.mergeData(data[0], data[1], data[2]));
        sidebar.onProfileChanged();
        assertEquals(2, sidebar.getSectionIndex(SidebarService.SECTION_PAIR_PHONE));
        sidebar.enableSection(SidebarService.SECTION_PAIR_PHONE, false);
        sidebar.onProfileChanged();
        assertFalse(sidebar.isSectionPinned(SidebarService.SECTION_PAIR_PHONE));
    }

    @Test
    public void updateButtonIsAddedOnceAfterSettings() {
        Application app = RuntimeEnvironment.getApplication();
        GlobalPreferences.instance(app);
        SidebarService sidebar = SidebarService.instance(app);
        sidebar.enableSection(SidebarService.SECTION_CHECK_UPDATES, false);
        AppPrefs prefs = AppPrefs.instance(app);
        String[] data = Helpers.splitData(prefs.getSidebarData());
        prefs.setSidebarData(Helpers.mergeData(data[0], data[1], data[2], data[3]));
        sidebar.onProfileChanged();
        assertEquals(sidebar.getSectionIndex(MediaGroup.TYPE_SETTINGS) + 1,
                sidebar.getSectionIndex(SidebarService.SECTION_CHECK_UPDATES));
        sidebar.enableSection(SidebarService.SECTION_CHECK_UPDATES, false);
        sidebar.onProfileChanged();
        assertFalse(sidebar.isSectionPinned(SidebarService.SECTION_CHECK_UPDATES));
    }

    @Test
    public void mutedPreviewIsEnabledOnceForOldProfiles() {
        Application app = RuntimeEnvironment.getApplication();
        GlobalPreferences.instance(app);
        MainUIData uiData = MainUIData.instance(app);
        assertEquals(MainUIData.CARD_PREVIEW_MUTED, uiData.getCardPreviewType());

        AppPrefs prefs = AppPrefs.instance(app);
        String[] data = new String[24];
        data[21] = String.valueOf(MainUIData.CARD_PREVIEW_DISABLED);
        prefs.setProfileData("main_ui_data2", Helpers.mergeData((Object[]) data));
        uiData.onProfileChanged();
        assertEquals(MainUIData.CARD_PREVIEW_MUTED, uiData.getCardPreviewType());

        uiData.setCardPreviewType(MainUIData.CARD_PREVIEW_DISABLED);
        uiData.persistNow();
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks();
        uiData.onProfileChanged();
        assertEquals(MainUIData.CARD_PREVIEW_DISABLED, uiData.getCardPreviewType());

        data[21] = String.valueOf(MainUIData.CARD_PREVIEW_FULL);
        prefs.setProfileData("main_ui_data2", Helpers.mergeData((Object[]) data));
        uiData.onProfileChanged();
        assertEquals(MainUIData.CARD_PREVIEW_FULL, uiData.getCardPreviewType());
    }

    @Test
    public void phoneLabelChangesColorWithRemoteFocus() {
        Application app = RuntimeEnvironment.getApplication();
        app.setTheme(R.style.App_Theme_DarkGrey_Browse);
        IconHeaderItemPresenter presenter = new IconHeaderItemPresenter(R.drawable.settings_cast, null);
        Presenter.ViewHolder holder = presenter.onCreateViewHolder(new FrameLayout(app));
        presenter.onBindViewHolder(holder, new PageRow(new HeaderItem(SidebarService.SECTION_PAIR_PHONE,
                app.getString(R.string.pair_phone))));
        TextView label = holder.view.findViewById(R.id.header_label);
        assertEquals("Ghép điện thoại", label.getText().toString());
        assertEquals(Color.WHITE, label.getCurrentTextColor());
        assertTrue(holder.view.requestFocus());
        assertEquals(Color.rgb(15, 15, 15), label.getCurrentTextColor());
    }

    @Test
    public void vietnameseCodeAndActionsFitOnTv() {
        Application app = RuntimeEnvironment.getApplication();
        app.setTheme(R.style.App_Theme_DarkGrey_GuidedStep);
        View screen = LayoutInflater.from(app).inflate(R.layout.add_device, new FrameLayout(app), false);
        TextView enableCast = screen.findViewById(R.id.pair_enable_cast);
        assertEquals(View.GONE, enableCast.getVisibility());
        enableCast.setVisibility(View.VISIBLE);
        TextView code = screen.findViewById(R.id.tv_code);
        code.setText("012 345 678 901");
        screen.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
        screen.layout(0, 0, 960, 540);
        assertEquals(1, code.getLineCount());
        assertEquals(code.length(), code.getLayout().getLineEnd(0));
        assertEquals("Lấy mã mới", ((TextView) screen.findViewById(R.id.pair_refresh)).getText().toString());
        assertNotNull(screen.findViewById(R.id.pair_done));
        assertEquals("Cho phép tìm TV qua Wi-Fi", enableCast.getText().toString());
        assertTrue(enableCast.getRight() <= ((View) enableCast.getParent()).getWidth());
        assertEquals(1, enableCast.getLineCount());
        assertFalse(screen.canScrollVertically(1));
    }
}
