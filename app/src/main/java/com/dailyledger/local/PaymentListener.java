package com.dailyledger.local;
import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class PaymentListener extends NotificationListenerService {
    @Override public void onNotificationPosted(StatusBarNotification sbn){
        if(sbn==null||!InboxStore.enabled(this))return;
        String source=PaymentRules.source(sbn.getPackageName());if(source==null)return;
        Notification n=sbn.getNotification();if(n==null||(n.flags & Notification.FLAG_GROUP_SUMMARY)!=0)return;
        Bundle e=n.extras;if(e==null)return;
        StringBuilder b=new StringBuilder();
        for(String k:new String[]{Notification.EXTRA_TITLE,Notification.EXTRA_TEXT,Notification.EXTRA_BIG_TEXT}){CharSequence x=e.getCharSequence(k);if(x!=null&&x.length()>0&&!b.toString().contains(x.toString())){if(b.length()>0)b.append('\n');b.append(x);}}
        String body=b.toString();if(body.length()>2000)return;
        long amount=PaymentRules.amount(sbn.getPackageName(),body);
        if(amount>0)InboxStore.add(this,sbn.getPackageName(),source,body,amount,sbn.getPostTime());
    }
}
