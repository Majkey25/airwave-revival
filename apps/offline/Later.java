package com.majkeylab.airwaveoffline;

import android.app.Activity;
import android.os.Bundle;

/** Decline the optional prompt. Never change activation state or handle HOME. */
public final class Later extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        finish();
    }
}
