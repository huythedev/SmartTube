package com.liskovsoft.smartyoutubetv2.tv.ui.adddevice;

import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.text.TextUtils;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AddDevicePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.AddDeviceView;
import com.liskovsoft.smartyoutubetv2.common.prefs.RemoteControlData;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;

public class AddDeviceActivity extends LeanbackActivity implements AddDeviceView {
    private AddDevicePresenter mPresenter;
    private TextView mCode;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.add_device);
        mCode = findViewById(R.id.tv_code);
        ViewCompat.setAccessibilityLiveRegion(mCode, ViewCompat.ACCESSIBILITY_LIVE_REGION_POLITE);
        mPresenter = AddDevicePresenter.instance(this);
        mPresenter.setView(this);
        findViewById(R.id.pair_done).setOnClickListener(v -> finish());
        findViewById(R.id.pair_refresh).setOnClickListener(v -> {
            mCode.setText(R.string.loading);
            mPresenter.updateDeviceCode();
        });
        RemoteControlData remote = RemoteControlData.instance(this);
        if (Build.VERSION.SDK_INT >= 21 && !remote.isDialEnabled()) {
            View enableCast = findViewById(R.id.pair_enable_cast);
            enableCast.setVisibility(View.VISIBLE);
            enableCast.setOnClickListener(v -> {
                remote.enableDial(true);
                Utils.updateRemoteControlService(this);
                v.setVisibility(View.GONE);
                findViewById(R.id.pair_done).requestFocus();
            });
        }
        mPresenter.onViewInitialized();
    }

    @Override
    public void showCode(String code) {
        boolean failed = TextUtils.isEmpty(code);
        mCode.setText(failed ? getString(R.string.pair_code_error) : code);
        if (failed) {
            findViewById(R.id.pair_refresh).requestFocus();
        }
    }

    @Override
    protected void onDestroy() {
        mPresenter.onViewDestroyed();
        super.onDestroy();
    }
}
