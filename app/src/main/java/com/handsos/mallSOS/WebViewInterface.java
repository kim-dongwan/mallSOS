package com.handsos.mallSOS;

import android.Manifest;
import android.annotation.TargetApi;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import android.provider.Settings;
import android.util.Log;
import android.view.Window;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.Toast;
public class WebViewInterface {


    public static int ACTION_MANAGE_OVERLAY_PERMISSION_REQUEST_CODE = 5469;
    private WebView mWebView;
    // Activity 와 Context 분리 (이승희)
    private Activity mActivity;
    private Context mContext;
    private final Handler handler = new Handler();
    public static final String PREFERENCES_NAME = "rebuild_preference";
    private static final String DEFAULT_VALUE_STRING = "";
    private static final boolean DEFAULT_VALUE_BOOLEAN = false;
    private static final int DEFAULT_VALUE_INT = -1;
    private static final long DEFAULT_VALUE_LONG = -1L;
    private static final float DEFAULT_VALUE_FLOAT = -1F;
    private SwipeRefreshLayout mSwipeRefreshLayout;

    private static SharedPreferences getPreferences(Context context) {

        return context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);

    }

    public WebViewInterface(Activity activity, WebView view) {
        mWebView = view;
        mActivity = activity;
        mContext = activity;
    }

    public WebViewInterface(Context context, WebView view) {
        mWebView = view;
        mContext = context;
    }

    @JavascriptInterface
    public void LoginUserIDSetting(final String WebID, final String WebPWD) {
        WebViewInterface.setString(mContext, "WebID", WebID);
        WebViewInterface.setString(mContext, "WebPWD", WebPWD);
  /*
        // 에디터객체.put타입( 저장시킬 이름, 저장시킬 값 )
        // 저장시킬 이름이 이미 존재하면 덮어씌움
        //editor.putBoolean("SAVE_LOGIN_DATA", checkBox.isChecked());
        editor.putString("WebCompanyID", WebCompanyID);
        editor.putString("WebID", WebID);
        editor.putString("WebPassword", WebPassword);
        // apply, commit 을 안하면 변경된 내용이 저장되지 않음
        editor.apply();

         */

    }

    public static void setString(Context context, String key, String value) {
        SharedPreferences prefs = getPreferences(context);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(key, value);
        editor.apply();
    }

    public static String getString(Context context, String key) {
        SharedPreferences prefs = getPreferences(context);
        return prefs.getString(key, DEFAULT_VALUE_STRING);

    }

    public static void setInt(Context context, String key, long value) {
        SharedPreferences prefs = getPreferences(context);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putLong(key, value);
        editor.apply();
    }

    public static long getInt(Context context, String key) {
        SharedPreferences prefs = getPreferences(context);
        return prefs.getLong(key, DEFAULT_VALUE_LONG);
    }

    public static boolean containCheck(Context context, String key) {
        SharedPreferences prefs = getPreferences(context);
        return prefs.contains(key);
    }

    @JavascriptInterface
    public void AndroidPermissionChange(String permission, String ViewYN) {
        if (mActivity == null) {
            return;
        }

        Log.d("permission", permission + ", " + ViewYN);

        if (permission.equals("OVERLAY")) {
            PermissionOverlay();
        } else {
            Toast.makeText(mActivity, String.valueOf(ViewYN), Toast.LENGTH_SHORT).show();
            if (ViewYN.equals("0")) {
                if (permission.equals("ACCESS_COARSE_LOCATION")) {
                    if (ContextCompat.checkSelfPermission(mActivity, android.Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                        ActivityCompat.requestPermissions(mActivity, new String[]{
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                Manifest.permission.ACCESS_FINE_LOCATION
                        }, 1);
                    }
                } else if (permission.equals("READ_CALL_LOG")) {
                    if (ContextCompat.checkSelfPermission(mActivity, android.Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) {
                        ActivityCompat.requestPermissions(mActivity, new String[]{
                                Manifest.permission.READ_CALL_LOG
                        }, 1);
                    }
                } else if (permission.equals("CALL_PHONE")) {
                    if (ContextCompat.checkSelfPermission(mActivity, android.Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
                        ActivityCompat.requestPermissions(mActivity, new String[]{
                                Manifest.permission.CALL_PHONE
                        }, 1);
                    }

                } else if (permission.equals("CAMERA")) {
                    if (ContextCompat.checkSelfPermission(mActivity, android.Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                        ActivityCompat.requestPermissions(mActivity, new String[]{
                                Manifest.permission.CAMERA
                        }, 1);
                    }

                }
               /*
               else
               {
                   ActivityCompat.requestPermissions(mContext, new String[]{
                           Manifest.permission.ACCESS_COARSE_LOCATION,
                           Manifest.permission.ACCESS_FINE_LOCATION,
                           Manifest.permission.CAMERA,
                           Manifest.permission.READ_CALL_LOG,
                           Manifest.permission.CALL_PHONE,
                           Manifest.permission.READ_EXTERNAL_STORAGE,
                           Manifest.permission.READ_PHONE_STATE
                   }, 1);
               }
                */
            } else {
                Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                        .setData(Uri.parse("package:" + mContext.getPackageName()));
                mActivity.startActivity(intent);
            }
        }
    }

    @TargetApi(Build.VERSION_CODES.M)  //M 버전 이상 API를 타겟으로,
    public void PermissionOverlay() {
        if (mActivity != null) {
            Log.d("dddd", "package:" + mActivity.getApplicationContext().getPackageName());
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + mActivity.getApplicationContext().getPackageName()));
            mActivity.startActivityForResult(intent, ACTION_MANAGE_OVERLAY_PERMISSION_REQUEST_CODE);
        }
    }


    @JavascriptInterface
    public String versionchk() //버전정보를 가져오기위함
    {
        try {
            PackageManager pm = mContext.getPackageManager();
            PackageInfo pInfo = pm.getPackageInfo(mContext.getPackageName(), 0);
            return pInfo.versionName;
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
            return null;
        }
    }

    @JavascriptInterface
    public String getSharedPreferences(String strName)
    {
        return WebViewInterface.getString(mContext, strName);
    }

    @JavascriptInterface
    public void webViewHistoryDel()
    {
        mActivity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                mWebView.clearHistory();
            }
        });
    }

    @JavascriptInterface
    public void outUrlPass(String url) {
        Log.d("JSOUT", "외부로 전달받은 URL: " + url);
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        mContext.startActivity(intent);
    }
}