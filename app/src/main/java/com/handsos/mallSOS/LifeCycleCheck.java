package com.handsos.mallSOS;
import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.util.Log;
import android.webkit.WebView;

import androidx.annotation.NonNull;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;
public class LifeCycleCheck extends Application implements LifecycleEventObserver {

    public boolean isForeground = false;
    private WebView mWebView;
    // Activity 와 Context 분리 (이승희)
    private Context CycleContexts;

    public LifeCycleCheck(Activity activity, WebView view) {
        mWebView = view;
        CycleContexts = activity;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        //Log.d("tag_lc", "옵저버 생성");
        ProcessLifecycleOwner.get().getLifecycle().addObserver(this);
    }

    @Override
    public void onStateChanged(@NonNull LifecycleOwner source, @NonNull Lifecycle.Event event) {
        //Log.d("tag_lc", "targetState : " + event.getTargetState() + " event : " + event);
        //백그라운드로 가는걸 체크
        if (event == Lifecycle.Event.ON_STOP) {
            isForeground = false;
            //포그라운드로 가는걸 체크
        } else if (event == Lifecycle.Event.ON_START) {
            //Log.d("tag_lc","호출");
            isForeground = true;
            String nowURL =  mWebView.getUrl();
            //Log.d("urlChk2",nowURL);
            if (nowURL!=null) {
                if (nowURL.contains("www1.handsos.com") || nowURL.contains("testhand.handsos.com")) {
                    Log.d("tag_lc", "호출한다");
                    //자동로그인하는
                    mWebView.loadUrl("javascript:js_LoginCookieRefresh('');");
                }
            }
        }
    }
}
