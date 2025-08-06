package com.handsos.mallSOS;

import static com.handsos.mallSOS.WebViewInterface.ACTION_MANAGE_OVERLAY_PERMISSION_REQUEST_CODE;

import android.Manifest;
import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Message;
import android.os.Parcelable;
import android.provider.MediaStore;
import android.provider.Settings;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.CookieSyncManager;
import android.webkit.GeolocationPermissions;
import android.webkit.JsResult;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

//import com.google.firebase.iid.FirebaseInstanceId;
import com.google.firebase.messaging.FirebaseMessaging;

import com.handsos.mallSOS.R;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

public class MainActivity extends AppCompatActivity {
    private static final String TYPE_IMAGE = "image/*";
    private static final int INPUT_FILE_REQUEST_CODE = 1;
    private ValueCallback<Uri> mUploadMessage;
    private ValueCallback<Uri[]> mFilePathCallback;
    private String mCameraPhotoPath;
    private SwipeRefreshLayout swipeRefreshLayout;

    private WebView mwv;
    public static Context mContext;

    public ValueCallback<Uri> filePathCallbackNormal;
    public ValueCallback<Uri[]> filePathCallbackLollipop;
    public final static int FILECHOOSER_NORMAL_REQ_CODE = 2001;
    public final static int FILECHOOSER_LOLLIPOP_REQ_CODE = 2002;
    private Uri cameraImageUri = null;

    // 쿠키관리 클래스 멤버변수 처리 (이승희)
    private CookieManager cookieManager = null;
    private CookieSyncManager cookieSyncManager = null;

    private long lastBackPressedTime = 0;
    private static final int BACK_PRESS_INTERVAL = 2000; // 2초

    private File createImageFile() throws IOException {
        // Create an image file name
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_PICTURES);
        File imageFile = File.createTempFile(
                imageFileName,  /* prefix */
                ".jpg",         /* suffix */
                storageDir      /* directory */
        );
        return imageFile;
    }
    @TargetApi(Build.VERSION_CODES.LOLLIPOP)
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        //super.onActivityResult(requestCode, resultCode, data);

        switch (requestCode)
        {
            case FILECHOOSER_NORMAL_REQ_CODE:
                if (resultCode == RESULT_OK)
                {
                    if (filePathCallbackNormal == null) return;
                    Uri result = (data == null || resultCode != RESULT_OK) ? null : data.getData();
                    filePathCallbackNormal.onReceiveValue(result);
                    filePathCallbackNormal = null;
                }
                break;
            case FILECHOOSER_LOLLIPOP_REQ_CODE:
                if (resultCode == RESULT_OK)
                {
                    if (filePathCallbackLollipop == null) return;
                    if (data == null)
                        data = new Intent();
                    if (data.getData() == null)
                        data.setData(cameraImageUri);

                    filePathCallbackLollipop.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
                    filePathCallbackLollipop = null;
                }
                else
                {
                    if (filePathCallbackLollipop != null)
                    {
                        filePathCallbackLollipop.onReceiveValue(null);
                        filePathCallbackLollipop = null;
                    }

                    if (filePathCallbackNormal != null)
                    {
                        filePathCallbackNormal.onReceiveValue(null);
                        filePathCallbackNormal = null;
                    }
                }
                break;
            default:

                break;
        }

        super.onActivityResult(requestCode, resultCode, data);
    }


    private Uri getResultUri(Intent data) {
        Uri result = null;
        if(data == null || TextUtils.isEmpty(data.getDataString())) {
            // If there is not data, then we may have taken a photo
            if(mCameraPhotoPath != null) {
                result = Uri.parse(mCameraPhotoPath);
            }
        } else {
            String filePath = "";
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                filePath = data.getDataString();
            } else {
                filePath = "file:" + RealPathUtil.getRealPath(this, data.getData());
            }
            result = Uri.parse(filePath);
        }

        return result;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults)
    {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == 1)
        {
            if (grantResults.length > 0)
            {
                for (int i=0; i<grantResults.length; ++i)
                {
                    Log.d("dddd", String.valueOf(grantResults[i]));
                    if ( Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU && permissions[i].contains("POST_NOTIFICATIONS")) {
                        //33이하에서 알람 권한 미 설정시 얼럿창 생성하지 않도록 설정 (이승희)
                    }else if (grantResults[i] == PackageManager.PERMISSION_DENIED)
                    {
                        // 하나라도 거부한다면.
                        new AlertDialog.Builder(this).setTitle("알림").setMessage("권한을 허용해주셔야 앱기능을 모두 사용할수 있습니다.\n추가설정을 원하시는경우\n[권한설정] ->[권한] -> [허용] 해주시기 바랍니다.")
                                .setPositiveButton("닫기", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface dialog, int which) {

                                    }
                                }).setNegativeButton("권한 설정", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface dialog, int which) {
                                        dialog.dismiss();
                                        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                                .setData(Uri.parse("package:" + getApplicationContext().getPackageName()));
                                        mContext.startActivity(intent);
                                    }
                                }).setCancelable(false).show();

                        return;
                    }
                }

            }
        }
    }



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        //startService(new Intent(this, TestService.class));
        setContentView(R.layout.activity_main);
        mContext = this;

        //FirebaseMessaging.getInstance().subscribeToTopic("new");
        //FirebaseInstanceId.getInstance().getToken();

        // 쿠키관리 클래스 초기화 처리 (이승희)
        cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
            CookieSyncManager.createInstance(this);
            cookieSyncManager = CookieSyncManager.getInstance();
        }

        mwv=(WebView)findViewById(R.id.activity_main_webview);


        swipeRefreshLayout = (SwipeRefreshLayout) findViewById(R.id.swipe_refresh);

        //WebSettings mws=mwv.getSettings();//Mobile Web Setting
        mwv.getSettings().setJavaScriptEnabled(true);//자바스크립트 허용
        mwv.getSettings().setLoadWithOverviewMode(true);//컨텐츠가 웹뷰보다 클 경우 스크린 크기에 맞게 조정
        mwv.getSettings().setBuiltInZoomControls(true); // 안드로이드에서 제공하는 줌 아이콘을 사용할 수 있도록 설정
        mwv.getSettings().setUseWideViewPort(true); //가로에 맞추기
        mwv.getSettings().setJavaScriptCanOpenWindowsAutomatically(true); //window.open을 허용할껀지 여부
        mwv.getSettings().setSupportMultipleWindows(true); //팝업켜서 사용할때 새로운 윈도우로 처리되도록
        //localStorage  사용하기 위함
        mwv.getSettings().setDomStorageEnabled(true);
        mwv.getSettings().setCacheMode(WebSettings.LOAD_DEFAULT);

        LifeCycleCheck checker = new LifeCycleCheck(MainActivity.this, mwv);
        checker.onCreate();

        //Log.d("WebURL","Main");
        if(Build.VERSION.SDK_INT > Build.VERSION_CODES.HONEYCOMB) {
            // Hide the zoom controls for HONEYCOMB+
            mwv.getSettings().setDisplayZoomControls(false);
        }

        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.ICE_CREAM_SANDWICH)
            mwv.getSettings().setTextZoom(100);

        //androidInApp 안드로이드 앱여부 , loginappcookie 로그인쿠키 관련 개발여부, appsetting 설정에 앱세팅 넣은지여부
        //callSetting 모바일 이지폰 개발여부 , versionChk 버전확인여부
        mwv.getSettings().setUserAgentString(mwv.getSettings().getUserAgentString() + " androidInApp");

        //if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
        //noinspection deprecation
//            CookieSyncManager.createInstance(this);
        //}

        if ( Build.VERSION.SDK_INT >= 23 )
        {

            String filePermission = Manifest.permission.READ_EXTERNAL_STORAGE;
            if ( Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ) {
                filePermission = Manifest.permission.READ_MEDIA_IMAGES;
            }

            // READ_EXTERNAL_STORAGE => READ_MEDIA_IMAGES 변경 (이승희)
            if (ContextCompat.checkSelfPermission( this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED
                    || ContextCompat.checkSelfPermission( this, filePermission) != PackageManager.PERMISSION_GRANTED
                    || ContextCompat.checkSelfPermission( this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

            ){

                // 전화, 위치수신, 카메라에 대한 권한요청, String배열로 복수개의 요청이 가능함
                // READ_EXTERNAL_STORAGE => READ_MEDIA_IMAGES 변경 (이승희)
                ActivityCompat.requestPermissions(this, new String[]{
                        Manifest.permission.CAMERA,
                        filePermission,
                        Manifest.permission.POST_NOTIFICATIONS
                }, 1);

            }
        }
        //refresh 리스너 등록
        swipeRefreshLayout.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {

            }
        });

        swipeRefreshLayout.getViewTreeObserver().addOnScrollChangedListener(new ViewTreeObserver.OnScrollChangedListener() {
            @Override
            public void onScrollChanged() {
                if (mwv.getUrl().contains("/rese/reseBoard.asp")) {
                    //swipeRefreshLayout.setEnabled(false);
                }else {
                    if (mwv.getScrollY() == 0) {
                        //  swipeRefreshLayout.setEnabled(true);
                    }else {
                        // swipeRefreshLayout.setEnabled(false);
                    }
                }
            }
        });


        swipeRefreshLayout.setEnabled(false);

        // 뒤로가기 콜백 등록
        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (mwv.canGoBack()) {
                    mwv.goBack();
                } else {
                    long now = System.currentTimeMillis();
                    if (now - lastBackPressedTime < BACK_PRESS_INTERVAL) {
                        // 두 번째 뒤로가기 -> 앱 종료
                        finish();
                    } else {
                        lastBackPressedTime = now;
                        Toast.makeText(MainActivity.this, "한 번 더 누르면 앱이 종료됩니다", Toast.LENGTH_SHORT).show();
                    }
                }
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);


        mwv.setWebViewClient(new WebViewClient(){

            //쿠키정보 동기화
            @Override
            public void onPageFinished(WebView view, String url)
            {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
                    if(cookieSyncManager != null){
                        cookieSyncManager.sync();
                    }
                } else {
                    cookieManager.flush();
                }
                //Log.d("onPageFinished", "onPageFinished");
            }

            @SuppressLint("MissingPermission")
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                // url null 처리 처리 (이승희)
                if(url == null){
                    return false;
                }

                Log.d("urlchk",url);

                //해당 URL로 접근시 외부 앱으로 실행시키기
                if (url.startsWith("intent://") || url.startsWith("intent:hdcardappcardansimclick://")) {
                    Log.d("urlchk", "인텐트 감지됨: " + url);
                    try {
                        Intent intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);

                        if (intent != null) {
                            try {
                                // 앱 실행 시도
                                startActivity(intent);
                                Log.d("urlchk", "startActivity 성공");
                            } catch (ActivityNotFoundException e) {
                                Log.e("urlchk", "앱 실행 실패 - Activity 없음");

                                // fallback url 처리
                                String fallbackUrl = intent.getStringExtra("browser_fallback_url");
                                if (fallbackUrl != null) {
                                    view.loadUrl(fallbackUrl);
                                } else {
                                    // 마켓 이동
                                    String packageName = intent.getPackage();
                                    if (packageName != null) {
                                        Uri marketUri = Uri.parse("market://details?id=" + packageName);
                                        Intent marketIntent = new Intent(Intent.ACTION_VIEW, marketUri);
                                        startActivity(marketIntent);
                                    }
                                }
                            }
                        }
                        return true;
                    } catch (Exception e) {
                        e.printStackTrace();
                        return false;
                    }
                }
                // 기타 커스텀 스킴 처리 (예: kftc-bankpay://, ispmobile://, kakaotalk:// 등)
                else if (url.startsWith("kftc-bankpay://") ||url.startsWith("ispmobile://")  || url.startsWith("kakaotalk://")|| url.startsWith("nidlogin://")) {
                    Log.d("urlchk","기타커스텀??");
                    try {
                        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                        startActivity(intent);
                        return true;
                    } catch (Exception e) {
                        e.printStackTrace();
                        // 앱이 없으면 마켓으로
                        Uri marketUri = Uri.parse("market://details?id=패키지명"); // 예: ispmobile
                        Intent marketIntent = new Intent(Intent.ACTION_VIEW, marketUri);
                        startActivity(marketIntent);
                        return true;
                    }
                }
                else if (url != null && (url.contains("yesoyes.co.kr")||url.contains("beautysns.com")||url.contains("www.handsos.com")||url.contains("www1.handsos.com")||url.contains("partnersos.com")||url.contains("storesos.com")||url.contains("facebook.com")||url.contains("band.us")||url.contains("twitter.com")||url.contains("plus.google.com"))) {
                    Log.d("urlchk","외부앱?");
                    view.getContext().startActivity(
                            new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                    return true;
                }else if(url.toLowerCase().contains("/login/appAutologin.asp")) {
                    //Log.d("loginchk","00000");

                    //쿠키가없다면 기기에 저장된 계정정보를 불러와서 처리하자 (20240830 김동완추가)
                    String strMemId = WebViewInterface.getString(mContext, "WebID");
                    String strMemPass = WebViewInterface.getString(mContext, "WebPWD");
                    String FCMToken = WebViewInterface.getString(mContext, "FCMToken");
                    if (!strMemId.isEmpty() && !strMemPass.isEmpty()) {
                        String strParmite = "strMemId=" + strMemId + "&userPWD="+strMemPass+ "&FCMToken="+FCMToken;
                        //Log.d("loginchk",url);
                        //Log.d("loginchk",strParmite);
                        view.postUrl(url,strParmite.getBytes());
                        return true;
                    }
                    finish();
                    restart();
                    return true;
                }
                else if(url.toLowerCase().contains("/work/mobile/phonereceive/appsetting.asp")){
                    /*
                    if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                            || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
                            || ContextCompat.checkSelfPermission( this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED
                            || ContextCompat.checkSelfPermission( this, Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED
                            || ContextCompat.checkSelfPermission( this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED
                            || ContextCompat.checkSelfPermission( this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
                            || ContextCompat.checkSelfPermission( this, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED*/
                    String parmet ="?1=1";
                    if(ContextCompat.checkSelfPermission(mContext, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED)
                    {
                        parmet = parmet +"&P_ACCESS_COARSE_LOCATION=1";
                    }
                    if(ContextCompat.checkSelfPermission(mContext, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED)
                    {
                        parmet = parmet +"&P_CALL_LOG=1";
                    }
                    if(ContextCompat.checkSelfPermission(mContext, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED)
                    {
                        parmet = parmet +"&P_CALL_PHONE=1";
                    }
                    if(ContextCompat.checkSelfPermission(mContext, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
                    {
                        parmet = parmet +"&P_CAMERA=1";
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {

                        if (Settings.canDrawOverlays(mContext)==true)
                        {
                            parmet = parmet +"&P_OVERLAY=1";
                        }
                    }
                    view.loadUrl(url+parmet);
                    return true;
                }else if(url.toLowerCase().contains("logouthide.asp")){
                    // 해당 URL 호출시 내부 데이터 삭제 및 쿠키 삭제 추가 => 비밀번호 저장을 위해 정보삭제 부분 주석처리 (이승희)
                    WebViewInterface.setString(mContext, "WebID", "");
                    WebViewInterface.setString(mContext, "WebPWD", "");
                    WebViewInterface.setString(mContext, "strType", "");
//                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
//                        cookieSyncManager.resetSync();
//                    }else{
//                        cookieManager.removeAllCookies(new ValueCallback<Boolean>() {
//                            @Override
//                            public void onReceiveValue(Boolean aBoolean) {
//                                // 모든 쿠키가 삭제되었을 때의 처리
//                            }
//                        });
//                    }

                    view.loadUrl(url);
                    return true;
                }
                else
                {
                    Log.d("urlchk","여기?");
                    //http가 아닌 다른실행시 외부프로그램 진행
                    if (url.startsWith("tel:") || url.startsWith("sms:") || url.startsWith("smsto:") || url.startsWith("mms:") || url.startsWith("mmsto:") || url.startsWith("market:"))
                    {
                        Log.d("urlchk","여기는아닐꺼고?");
                        Intent intent = new Intent(Intent.ACTION_VIEW,Uri.parse(url));
                        startActivity(intent);
                        return true;
                    }else{
                        Log.d("urlchk","????");
                        view.loadUrl(url);
                        return true;
                    }
                }
            }
        });

        mwv.setWebChromeClient(new WebChromeClient(){
            @Override
            public boolean onJsAlert(WebView view, String url, String message, JsResult result) {
                return super.onJsAlert(view, url, message, result);
            }

            @Override
            public void onCloseWindow(WebView w) {
                super.onCloseWindow(w);
            }
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                // callback.invoke(String origin, boolean allow, boolean remember);
                callback.invoke(origin, true, false);
            }

            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog, boolean userGesture,Message resultMsg) {
                if(view == null || view.getHandler() == null || view.getHandler().obtainMessage() == null){
                    return false;
                }

                Message href = view.getHandler().obtainMessage();

                view.requestFocusNodeHref(href);

                String url = href.getData().getString("url");
                //WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
                //transport.setWebView(targetWebView);
                //resultMsg.sendToTarget();
                if (url==null)
                {
                    url="";
                }
                Log.d("popchk", "URL"+url);
                //Log.d("URLLog", "URL"+url);
                if (url != null && (url.contains("yesoyes.co.kr")||url.contains("beautysns.com")||url.contains("www.handsos.com")||url.contains("www1.handsos.com")||url.contains("partnersos.com")||url.contains("storesos.com")||url.contains("facebook.com")||url.contains("band.us")||url.contains("twitter.com")||url.contains("plus.google.com")||url.contains("intent"))) {
                    view.getContext().startActivity(
                            new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                    return false;
                }else if (url.startsWith("tel:") || url.startsWith("sms:") || url.startsWith("smsto:") || url.startsWith("mms:") || url.startsWith("mmsto:") || url.startsWith("market:"))
                {
                    Intent intent = new Intent(Intent.ACTION_VIEW,Uri.parse(url));
                    startActivity(intent);
                    return false;
                }
                else {
                    if(url.toLowerCase().contains("/login/applogindate.asp")) {
                        //쿠키가없다면 기기에 저장된 계정정보를 불러와서 처리하자 (20240830 김동완추가)
                        String strMemId = WebViewInterface.getString(mContext, "WebID");
                        String strMemPass = WebViewInterface.getString(mContext, "WebPWD");
                        String FCMToken = WebViewInterface.getString(mContext, "FCMToken");
                        if (!strMemId.isEmpty() && !strMemPass.isEmpty()) {
                            String strParmite = "strMemId=" + strMemId + "&userPWD="+strMemPass+ "&FCMToken="+FCMToken;
                            view.postUrl(url, strParmite.getBytes());
                        } else {
                            finish();
                            restart();
                        }

                    }
                    else {
                        final Dialog dialog = new Dialog(view.getContext());
                        final WebView newWebView = new WebView(view.getContext());
                        WebSettings webSettings = newWebView.getSettings();
                        webSettings.setJavaScriptEnabled(true);
                        webSettings.setLoadWithOverviewMode(true);//컨텐츠가 웹뷰보다 클 경우 스크린 크기에 맞게 조정
                        webSettings.setBuiltInZoomControls(true); // 안드로이드에서 제공하는 줌 아이콘을 사용할 수 있도록 설정
                        webSettings.setUseWideViewPort(true); //가로에 맞추기
                        webSettings.setJavaScriptCanOpenWindowsAutomatically(true); //window.open을 허용할껀지 여부
                        webSettings.setSupportMultipleWindows(false);
                        webSettings.setCacheMode(WebSettings.LOAD_DEFAULT);
                        //localStorage  사용하기 위함
                        webSettings.setDomStorageEnabled(true);
                        dialog.setContentView(newWebView);
                        dialog.setCanceledOnTouchOutside(false);
                        ViewGroup.LayoutParams params = dialog.getWindow().getAttributes();
                        params.width = ViewGroup.LayoutParams.MATCH_PARENT;
                        params.height = ViewGroup.LayoutParams.MATCH_PARENT;
                        dialog.getWindow().setAttributes((WindowManager.LayoutParams) params);
                        webSettings.setUserAgentString(mwv.getSettings().getUserAgentString() + " androidInApp");
                        dialog.setOnKeyListener(new DialogInterface.OnKeyListener() {
                            @Override
                            public boolean onKey(DialogInterface dialog, int keyCode, KeyEvent event) {
                                if (keyCode == KeyEvent.KEYCODE_BACK) {
                                    newWebView.loadUrl("javascript:self.close();");
                                    return true;
                                } else {
                                    return false;
                                }
                            }
                        });
                        dialog.show();
                        newWebView.setWebChromeClient(new WebChromeClient() {
                            @Override
                            public void onCloseWindow(WebView window) {

                                dialog.dismiss();
                            }

                            // For Android Version < 3.0
                            public void openFileChooser(ValueCallback<Uri> uploadMsg) {
                                //System.out.println("WebViewActivity OS Version : " + Build.VERSION.SDK_INT + "\t openFC(VCU), n=1");
                                mUploadMessage = uploadMsg;
                                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                                intent.addCategory(Intent.CATEGORY_OPENABLE);
                                intent.setType(TYPE_IMAGE);
                                startActivityForResult(intent, INPUT_FILE_REQUEST_CODE);
                            }

                            // For 3.0 <= Android Version < 4.1
                            public void openFileChooser(ValueCallback<Uri> uploadMsg, String acceptType) {
                                //System.out.println("WebViewActivity 3<A<4.1, OS Version : " + Build.VERSION.SDK_INT + "\t openFC(VCU,aT), n=2");
                                openFileChooser(uploadMsg, acceptType, "");
                            }

                            // For 4.1 <= Android Version < 5.0
                            public void openFileChooser(ValueCallback<Uri> uploadFile, String acceptType, String capture) {
                                //Log.d(getClass().getName(), "openFileChooser : "+acceptType+"/"+capture);
                                mUploadMessage = uploadFile;
                                imageChooser();
                            }

                            // For Android Version 5.0+
                            // Ref: https://github.com/GoogleChrome/chromium-webview-samples/blob/master/input-file-example/app/src/main/java/inputfilesample/android/chrome/google/com/inputfilesample/MainFragment.java

                            @RequiresApi(api = Build.VERSION_CODES.LOLLIPOP)
                            public boolean onShowFileChooser(
                                    WebView webView, ValueCallback<Uri[]> filePathCallback,
                                    FileChooserParams fileChooserParams) {
                                //Log.d("MainActivity", "5.0+");

                                // Callback 초기화 (중요!)
                                if (filePathCallbackLollipop != null) {
                                    filePathCallbackLollipop.onReceiveValue(null);
                                    filePathCallbackLollipop = null;
                                }
                                filePathCallbackLollipop = filePathCallback;

                                boolean isCapture = fileChooserParams.isCaptureEnabled();
                                runCamera(isCapture,1);
                                return true;
                            }

                            private void imageChooser() {
                                Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                                if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
                                    // Create the File where the photo should go
                                    File photoFile = null;
                                    try {
                                        photoFile = createImageFile();
                                        takePictureIntent.putExtra("PhotoPath", mCameraPhotoPath);
                                    } catch (IOException ex) {
                                        // Error occurred while creating the File
                                        Log.e(getClass().getName(), "Unable to create Image File", ex);
                                    }

                                    // Continue only if the File was successfully created
                                    if (photoFile != null) {
                                        mCameraPhotoPath = "file:"+photoFile.getAbsolutePath();
                                        takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT,
                                                Uri.fromFile(photoFile));
                                    } else {
                                        takePictureIntent = null;
                                    }
                                }

                                Intent contentSelectionIntent = new Intent(Intent.ACTION_GET_CONTENT);
                                contentSelectionIntent.addCategory(Intent.CATEGORY_OPENABLE);
                                contentSelectionIntent.setType(TYPE_IMAGE);

                                Intent[] intentArray;
                                if(takePictureIntent != null) {
                                    intentArray = new Intent[]{takePictureIntent};
                                } else {
                                    intentArray = new Intent[0];
                                }

                                Intent chooserIntent = new Intent(Intent.ACTION_CHOOSER);
                                chooserIntent.putExtra(Intent.EXTRA_INTENT, contentSelectionIntent);
                                chooserIntent.putExtra(Intent.EXTRA_TITLE, "Image Chooser");
                                chooserIntent.putExtra(Intent.EXTRA_INITIAL_INTENTS, intentArray);

                                startActivityForResult(chooserIntent, INPUT_FILE_REQUEST_CODE);
                            }

                        });



                        newWebView.setWebViewClient(new WebViewClient() {
                            @Override
                            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                                Log.d("popchk",url);
                                if (url == null) {
                                    return false;
                                } else if (url.toLowerCase().contains("/login/applogindate.asp")) {
                                    //쿠키가없다면 기기에 저장된 계정정보를 불러와서 처리하자 (20240830 김동완추가)
                                    String userID = WebViewInterface.getString(mContext, "WebID");
                                    String userPWD = WebViewInterface.getString(mContext, "WebPWD");
                                    String FCMToken = WebViewInterface.getString(mContext, "FCMToken");
                                    if (!userID.equals("") && !userPWD.equals("")) {
                                        Log.d("popchk","22222");

                                        String strParmite = "FCMToken=" + FCMToken + "&userID=" + userID + "&userPWD=" + userPWD;
                                        strParmite = strParmite + "&strpopup=1";
                                        Log.d("popchk",strParmite);
                                        view.postUrl(url, strParmite.getBytes());
                                    }
                                    return false;
                                }
                                return false;
                            }

                        });
                        ((WebView.WebViewTransport) resultMsg.obj).setWebView(newWebView);
                        resultMsg.sendToTarget();

                    }
                    return true;
                }

            }

            // For Android Version < 3.0
            public void openFileChooser(ValueCallback<Uri> uploadMsg) {
                //System.out.println("WebViewActivity OS Version : " + Build.VERSION.SDK_INT + "\t openFC(VCU), n=1");
                mUploadMessage = uploadMsg;
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType(TYPE_IMAGE);
                startActivityForResult(intent, INPUT_FILE_REQUEST_CODE);
            }

            // For 3.0 <= Android Version < 4.1
            public void openFileChooser(ValueCallback<Uri> uploadMsg, String acceptType) {
                //System.out.println("WebViewActivity 3<A<4.1, OS Version : " + Build.VERSION.SDK_INT + "\t openFC(VCU,aT), n=2");
                openFileChooser(uploadMsg, acceptType, "");
            }

            // For 4.1 <= Android Version < 5.0
            public void openFileChooser(ValueCallback<Uri> uploadFile, String acceptType, String capture) {
                //Log.d(getClass().getName(), "openFileChooser : "+acceptType+"/"+capture);
                mUploadMessage = uploadFile;
                imageChooser();
            }

            // For Android Version 5.0+
            // Ref: https://github.com/GoogleChrome/chromium-webview-samples/blob/master/input-file-example/app/src/main/java/inputfilesample/android/chrome/google/com/inputfilesample/MainFragment.java

            @RequiresApi(api = Build.VERSION_CODES.LOLLIPOP)
            public boolean onShowFileChooser(
                    WebView webView, ValueCallback<Uri[]> filePathCallback,
                    FileChooserParams fileChooserParams) {
                Log.d("MainActivity", "5.0+");

                // Callback 초기화 (중요!)
                if (filePathCallbackLollipop != null) {
                    filePathCallbackLollipop.onReceiveValue(null);
                    filePathCallbackLollipop = null;
                }
                filePathCallbackLollipop = filePathCallback;

                boolean isCapture = fileChooserParams.isCaptureEnabled();
                runCamera(isCapture,1);
                return true;
            }

            private void imageChooser() {
                Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
                    // Create the File where the photo should go
                    File photoFile = null;
                    try {
                        photoFile = createImageFile();
                        takePictureIntent.putExtra("PhotoPath", mCameraPhotoPath);
                    } catch (IOException ex) {
                        // Error occurred while creating the File
                        Log.e(getClass().getName(), "Unable to create Image File", ex);
                    }

                    // Continue only if the File was successfully created
                    if (photoFile != null) {
                        mCameraPhotoPath = "file:"+photoFile.getAbsolutePath();
                        takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT,
                                Uri.fromFile(photoFile));
                    } else {
                        takePictureIntent = null;
                    }
                }

                Intent contentSelectionIntent = new Intent(Intent.ACTION_GET_CONTENT);
                contentSelectionIntent.addCategory(Intent.CATEGORY_OPENABLE);
                contentSelectionIntent.setType(TYPE_IMAGE);

                Intent[] intentArray;
                if(takePictureIntent != null) {
                    intentArray = new Intent[]{takePictureIntent};
                } else {
                    intentArray = new Intent[0];
                }

                Intent chooserIntent = new Intent(Intent.ACTION_CHOOSER);
                chooserIntent.putExtra(Intent.EXTRA_INTENT, contentSelectionIntent);
                chooserIntent.putExtra(Intent.EXTRA_TITLE, "Image Chooser");
                chooserIntent.putExtra(Intent.EXTRA_INITIAL_INTENTS, intentArray);

                startActivityForResult(chooserIntent, INPUT_FILE_REQUEST_CODE);
            }
        });

        // 웹뷰 연동 이동 (이승희)
        Object mWebViewInterface = new WebViewInterface(MainActivity.this, mwv);
        mwv.addJavascriptInterface(mWebViewInterface, "android");

        Intent intent = getIntent();
        //mwv.getSettings().setUserAgentString(mwv.getSettings().getUserAgentString() + " androidInApp appPhoneReceive");
        // 아래 부분에서 문제가 생겼을거라 추측하여 변수체크 추가 (이승희)
        String SendURL = null;

        if (intent != null && intent.hasExtra("SendURL")) {
            SendURL = intent.getStringExtra("SendURL");
        }

//        String LoginYN =  WebViewInterface.getString(mContext, "LoginYN");
//        Log.d("onDestroy",LoginYN);

        // 앱 종료시 LoginYN 0 처리로 로그인 안되는 것처럼 보이던 현상 변경 처리 (이승희)
        // 추후 LoginYN 확인 후 삭제처리 요망 (이승희)
        String strMemId = WebViewInterface.getString(mContext, "WebID");
        String strMemPass = WebViewInterface.getString(mContext, "WebPWD");
        String FCMToken = WebViewInterface.getString(mContext, "FCMToken");

        Log.d("MyFirebaseMsgService","chk");
        if (SendURL!=null && !SendURL.trim().isEmpty()) {
            Log.d("MyFirebaseMsgService", SendURL);
        }

        // LoginYN => 저장된 데이터가 있을시 자동 로그인 처리로 변경 (이승희)
        // StrGubun 값에 따른 url 변경시 저장된 값이 있을 경우에만 처리되도록 로직 순서 변경 처리 (이승희)
        if (!strMemId.isEmpty() && !strMemPass.isEmpty()) {
            if (SendURL!=null && !SendURL.trim().isEmpty()) {
                Log.d("MyFirebaseMsgService", "푸시로 받은 페이지 이동: " + SendURL);
                mwv.loadUrl(SendURL);
            }
            else
            {
                String Urlparmet = "?strMemId="+strMemId+"&strMemPass="+strMemPass+"&FCMToken="+FCMToken;
                Log.d("sendChk",mContext.getResources().getString(R.string.defaultURL)+"/Login/appAutologin.asp"+Urlparmet);
                mwv.loadUrl(mContext.getResources().getString(R.string.defaultURL)+"/Login/appAutologin.asp"+Urlparmet);
            }

        } else {
            Log.d("sendChk", mContext.getResources().getString(R.string.defaultURL));
            mwv.loadUrl(mContext.getResources().getString(R.string.defaultURL)+"/default.asp");
        }

        //mwv.loadUrl("http://www.handsos.com");
        // mwv.loadUrl("http://testhand.handsos.com/login/login.asp");
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        // 크기 변경 시 처리할 로직을 여기에 추가
    }


    // 카메라 기능 구현
    private void runCamera(boolean _isCapture, int selectedType) {
        Intent intentCamera = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);

//        File path = Environment.getExternalStorageDirectory();
//        File file = new File(path, "temp.png"); // temp.png 는 카메라로 찍었을 때 저장될 파일명이므로 사용자 마음대로

//        cameraImageUri = Uri.fromFile(file);

        // 기존 파일 처리로 업로드가 불가능하기 때문에 FileProvider 로 변경 (이승희)
        // 파일 생성 위치 변경 필요시 /download 등 폴더로 변경 요망 ( / 루트 기본파일 생성 불가함) (이승희)
        File file = new File(getApplicationContext().getCacheDir(), "temp.png");
        cameraImageUri = FileProvider.getUriForFile(MainActivity.this, "com.handsos.fileprovider", file);
        intentCamera.putExtra(MediaStore.EXTRA_OUTPUT, cameraImageUri);

        if (!_isCapture) { // 선택팝업 카메라, 갤러리 둘다 띄우고 싶을 때
            Intent pickIntent = new Intent(Intent.ACTION_PICK);

            if (selectedType == 1) {
                pickIntent.setType(MediaStore.Images.Media.CONTENT_TYPE);
                pickIntent.setData(MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            }
            else if(selectedType == 2) {
                pickIntent.setType(MediaStore.Video.Media.CONTENT_TYPE);
                pickIntent.setData(MediaStore.Video.Media.EXTERNAL_CONTENT_URI);
            }

            String pickTitle = "사진 가져올 방법을 선택하세요.";
            Intent chooserIntent = Intent.createChooser(pickIntent, pickTitle);

            // 카메라 intent 포함시키기..
            chooserIntent.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Parcelable[]{intentCamera});
            startActivityForResult(chooserIntent, FILECHOOSER_LOLLIPOP_REQ_CODE);
        }
        else {// 바로 카메라 실행..
            startActivityForResult(intentCamera, FILECHOOSER_LOLLIPOP_REQ_CODE);
        }
    }

    public void restart(){

        Intent i = getBaseContext().getPackageManager().
                getLaunchIntentForPackage(getBaseContext().getPackageName());
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }
    //쿠키정보 동기화
    @Override
    protected void onResume() {
        super.onResume();

        if (cookieSyncManager != null) {
            cookieSyncManager.startSync();
        }
    }
    //쿠키정보 동기화
    @Override
    protected void onPause() {
        super.onPause();

        if (cookieSyncManager != null) {
            cookieSyncManager.stopSync();
        }
    }
    public static Context MaingetContext() {
        return mContext;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (mwv.canGoBack()) {
                mwv.goBack();
                return false;
            }
            // 웹이 일부 컨트롤을 하여, 앱이 정상적으로 종료되지 않는 문제로 완전 종료를 위해 코드 추가 (이승희)
            if(event.isTracking()){
                finish();
            }
        }
        return super.onKeyDown(keyCode, event);
    }


    @Override
    public void onDestroy() {
        super.onDestroy();
        //강제종료시 로그인된여부 없음으로 처리
        Log.d("onDestroy","종료");
        //WebViewInterface.setString(mContext, "LoginYN","0");
        // 완전 종료를 위해 코드 추가 (이승희)
        android.os.Process.killProcess(android.os.Process.myPid());
    }

    class myWebViewClient extends WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            view.loadUrl(url);
            return true;
        }

        @Override
        public void onPageFinished(WebView webView, String url) {


            String webUrl = webView.getUrl();
            System.out.println(webUrl);

            super.onPageFinished(webView, url);
        }

    }
}
