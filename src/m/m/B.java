package m.m;

import android.app.*;
import android.content.*;
import android.provider.Telephony;
import android.telephony.SmsMessage;

public class B extends BroadcastReceiver {
    public void onReceive(Context c, Intent i) {
        if (i == null) return;
        String act = i.getAction();
        boolean deliv = Telephony.Sms.Intents.SMS_DELIVER_ACTION.equals(act);
        if (!deliv) {
            if (!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(act)) return;
            if (c.getPackageName().equals(Telephony.Sms.getDefaultSmsPackage(c))) return;
        }
        SmsMessage[] msgs = Telephony.Sms.Intents.getMessagesFromIntent(i);
        if (msgs == null || msgs.length == 0) return;

        String addr = "";
        long sent = System.currentTimeMillis();
        StringBuilder sb = new StringBuilder();
        for (SmsMessage m : msgs) {
            if (m == null) continue;
            if (addr.isEmpty()) {
                String a = m.getDisplayOriginatingAddress();
                if (a == null) a = m.getOriginatingAddress();
                if (a != null) addr = a;
                long ts = m.getTimestampMillis();
                if (ts > 0) sent = ts;
            }
            String b = m.getDisplayMessageBody();
            if (b == null) b = m.getMessageBody();
            if (b != null) sb.append(b);
        }
        String body = sb.toString();

        if (deliv) {
            try {
                ContentValues v = new ContentValues();
                v.put("address", addr);
                v.put("body", body);
                v.put("date", System.currentTimeMillis());
                v.put("date_sent", sent);
                v.put("read", 0);
                v.put("seen", 0);
                c.getContentResolver().insert(Telephony.Sms.Inbox.CONTENT_URI, v);
            } catch (Throwable ignored) {}
        }

        try {
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            if (nm == null) return;
            nm.createNotificationChannel(new NotificationChannel("s", "SMS", NotificationManager.IMPORTANCE_HIGH));
            Intent open = new Intent(c, M.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            Notification n = new Notification.Builder(c, "s")
                    .setSmallIcon(android.R.drawable.sym_action_chat)
                    .setContentTitle(addr)
                    .setContentText(body)
                    .setCategory(Notification.CATEGORY_MESSAGE)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setAutoCancel(true)
                    .setContentIntent(pi)
                    .build();
            nm.notify((int) System.nanoTime(), n);
        } catch (Throwable ignored) {}
    }
}
