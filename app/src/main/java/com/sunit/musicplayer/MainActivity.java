package com.sunit.musicplayer;

import android.Manifest;
import android.app.Activity;
import android.content.ContentUris;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private WebView web;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setAllowUniversalAccessFromFileURLs(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.addJavascriptInterface(new Bridge(), "AndroidSongs");
        web.loadUrl("file:///android_asset/index.html");
        String perm = Build.VERSION.SDK_INT >= 33
            ? Manifest.permission.READ_MEDIA_AUDIO
            : Manifest.permission.READ_EXTERNAL_STORAGE;
        if (checkSelfPermission(perm) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{perm}, 1);
    }

    @Override public void onRequestPermissionsResult(int c, String[] p, int[] r) {
        web.reload();
    }

    public class Bridge {
        @JavascriptInterface public String getSongs() {
            JSONArray arr = new JSONArray();
            String[] cols = Build.VERSION.SDK_INT >= 29
                ? new String[]{MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
                               MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.RELATIVE_PATH}
                : new String[]{MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
                               MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.DATA};
            try (Cursor cur = getContentResolver().query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, cols,
                    MediaStore.Audio.Media.IS_MUSIC + "!=0", null,
                    MediaStore.Audio.Media.TITLE + " ASC")) {
                if (cur == null) return "[]";
                while (cur.moveToNext()) {
                    long id = cur.getLong(0);
                    String folder = cur.getString(3);
                    if (folder == null) folder = "";
                    if (Build.VERSION.SDK_INT < 29) {
                        int slash = folder.lastIndexOf('/');
                        folder = slash > 0 ? folder.substring(0, slash) : "";
                        folder = folder.replaceFirst("^/storage/emulated/\\d+/", "")
                                       .replaceFirst("^/sdcard/", "");
                    }
                    folder = folder.replaceAll("/+$", "");
                    JSONObject o = new JSONObject();
                    o.put("id", id);
                    o.put("title", cur.getString(1));
                    o.put("artist", cur.getString(2));
                    o.put("folder", folder);
                    o.put("url", ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id).toString());
                    arr.put(o);
                }
            } catch (Exception e) { return "[]"; }
            return arr.toString();
        }
    }
}