package com.carhome.launcher;

import android.app.Activity;
import android.os.Bundle;

/** Full-screen music / video controls. Pinch in, drag the corner, or press Back to return to the panel. */
public class MediaActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.init(this);
        Palette p = Palette.get(this);
        Ui.applyWindow(this, p);
        MediaPanel panel = new MediaPanel(this, p, MediaPanel.FULL, false, new MediaPanel.SimpleHost() {
            @Override
            public void onShrink() {
                finish();
            }
        });
        setContentView(Ui.frame(this, panel.view, p.bg));
    }

    @Override
    protected void onResume() {
        super.onResume();
        DrivingOverlay.enterApp(this);
    }

    @Override
    protected void onPause() {
        DrivingOverlay.leaveApp(this);
        super.onPause();
    }
}
