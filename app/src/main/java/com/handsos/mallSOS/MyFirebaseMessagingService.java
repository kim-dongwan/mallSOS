package com.handsos.mallSOS;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.media.RingtoneManager;
import android.os.Build;
import android.util.Log;
import android.view.WindowManager;

import androidx.core.app.NotificationCompat;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

public class MyFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "MyFirebaseMsgService";
    private static Context MmContexts;

    // 새로운 토큰이 생성될 때
    @Override
    public void onNewToken(String token) {
        super.onNewToken(token);
        Log.d(TAG, "New token: " + token);
        WebViewInterface.setString(this, "FCMToken", token);
        // 서버에 토큰 전송 필요 시 여기에 구현
    }

    // 푸시 메시지를 받았을 때
    @Override
    public void onMessageReceived(RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);
        MmContexts = getApplicationContext();

        // 로그 확인
        Log.d(TAG, "From: " + remoteMessage.getFrom());

        String title = "";
        String message = "";
        String url = "https://mall.handsos.com/default.asp";

        String strMemId = WebViewInterface.getString(MmContexts, "WebID");
        String strMemPass = WebViewInterface.getString(MmContexts, "WebPWD");
        
        //계정이없다면 받지말자 푸쉬
        if (!strMemId.isEmpty() && !strMemPass.isEmpty()) {
            // 데이터 메시지 처리
            if (remoteMessage.getData().size() > 0) {
                Log.d(TAG, "Message data payload: " + remoteMessage.getData());
                message = remoteMessage.getData().get("body");
                title = remoteMessage.getData().get("title");
                String tmpUrl = remoteMessage.getData().get("url");
                if (tmpUrl != null && !tmpUrl.trim().isEmpty()) {
                    url = tmpUrl;
                }
            }
            Log.d(TAG, "SendURL: " + url);
            Intent intent = new Intent(MmContexts, MainActivity.class);
            intent.setAction(Intent.ACTION_MAIN);
            intent.putExtra("SendURL", url);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

            PendingIntent pendingIntent = PendingIntent.getActivity(
                    this,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            NotificationManager notificationManager =
                    (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

            String channelId = "mallSOS";

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel channel = new NotificationChannel(
                        channelId,
                        "알림 채널",
                        NotificationManager.IMPORTANCE_HIGH // 중요도를 HIGH로 해야 팝업(Heads-up) 알림 뜸
                );
                channel.enableLights(true); // LED 불빛 허용
                channel.setLightColor(Color.RED); // LED 불빛 색상
                channel.enableVibration(true); // 진동 허용
                channel.setVibrationPattern(new long[]{0, 500, 100, 500}); // 진동 패턴
                notificationManager.createNotificationChannel(channel);
            }

            NotificationCompat.Builder notificationBuilder = new NotificationCompat.Builder(this, channelId)
                    .setSmallIcon(R.drawable.ic_launcher) // 작은 아이콘
                    .setLargeIcon(BitmapFactory.decodeResource(getResources(), R.drawable.ic_launcher)) // 큰 아이콘
                    .setContentTitle(title.isEmpty() ? "알림" : title)
                    .setContentText(message.isEmpty() ? "새로운 알림이 도착했습니다" : message)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(message)) // 긴 텍스트 스타일 적용
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_HIGH) // 알림 우선순위 HIGH
                    .setVibrate(new long[]{0, 500, 100, 500}) // 진동 패턴
                    .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)) // 기본 알림 소리
                    .setContentIntent(pendingIntent);

            notificationManager.notify((int) System.currentTimeMillis(), notificationBuilder.build());
        }
    }
}