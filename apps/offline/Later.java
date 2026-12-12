package com.majkeylab.airwaveoffline;

import android.app.Activity;
import android.content.ContentValues;
import android.content.pm.ProviderInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

/** Decline the optional prompt. Never change activation state or handle HOME. */
public final class Later extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            if ("RECON_UPDATE_AND_ACTIVATE".equals(getIntent().getAction())
                    && "Snow2".equals(Build.MODEL) && "lean_jet".equals(Build.PRODUCT)
                    && Build.VERSION.SDK_INT == 16) markReminderRead();
        } catch (RuntimeException ignored) {
            // A missing or restricted message center must never block the original startup.
        } finally {
            finish();
        }
    }

    private void markReminderRead() {
        String authority = "com.reconinstruments.messagecenter";
        ProviderInfo provider = getPackageManager().resolveContentProvider(authority, 0);
        if (provider == null || !authority.equals(provider.packageName)) return;
        // Use the viewer's read flag. Category and group IDs differ between installations.
        ContentValues read = new ContentValues();
        read.put("Processed", 1);
        getContentResolver().update(Uri.parse("content://" + authority + "/Messages"), read,
            "Processed=0 AND Text=? AND CategoryID IN (SELECT c._id FROM MessageCategories c "
                + "JOIN MessageGroups g ON c.GroupID=g._id WHERE c.Uri=? AND g.uri=? AND g.APK=?)",
            new String[]{"Update and activate your HUD", "com.reconinstruments.lock.update",
                "com.reconinstruments.lock", "com.reconinstruments.applauncher"});
    }
}
