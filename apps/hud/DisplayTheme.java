package com.majkeylab.airwave;

import android.content.*;
import android.content.pm.PackageManager;
import android.database.*;
import android.net.Uri;
import android.os.Binder;
import android.os.Process;

/** Read-only theme index for the matching signed companion and a local ADB session. */
public final class DisplayTheme extends ContentProvider {
    @Override public boolean onCreate() { return true; }
    @Override public Cursor query(Uri uri, String[] columns, String where, String[] args, String order) {
        Context context=getContext();
        int uid=Binder.getCallingUid();
        if (uid!=2000 && context.getPackageManager().checkSignatures(uid,Process.myUid())
                !=PackageManager.SIGNATURE_MATCH) throw new SecurityException("Different signer");
        if (!"/theme".equals(uri.getPath())) throw new IllegalArgumentException("Expected /theme");
        MatrixCursor cursor=new MatrixCursor(new String[]{"theme"});
        cursor.addRow(new Object[]{context.getSharedPreferences("display",Context.MODE_PRIVATE).getInt("theme",0)});
        return cursor;
    }
    @Override public String getType(Uri uri) { return "vnd.android.cursor.item/vnd.airwave.theme"; }
    @Override public Uri insert(Uri uri,ContentValues values) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri uri,ContentValues values,String where,String[] args) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri uri,String where,String[] args) { throw new UnsupportedOperationException(); }
}
