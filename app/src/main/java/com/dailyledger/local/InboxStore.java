package com.dailyledger.local;
import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.UUID;

final class InboxStore {
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("payment_inbox",Context.MODE_PRIVATE);}
    static boolean enabled(Context c){return prefs(c).getBoolean("enabled",false);}
    static synchronized void setEnabled(Context c,boolean enabled){prefs(c).edit().putBoolean("enabled",enabled).apply();}
    static synchronized JSONArray list(Context c){try{return new JSONArray(prefs(c).getString("items","[]"));}catch(Exception e){return new JSONArray();}}
    static synchronized void add(Context c,String pkg,String source,String body,long amount,long time){
        if(!enabled(c))return;
        JSONArray old=list(c); String fingerprint=pkg+"\n"+body;
        for(int i=0;i<old.length();i++){JSONObject v=old.optJSONObject(i);if(v!=null&&fingerprint.equals(v.optString("fingerprint"))&&Math.abs(time-v.optLong("time"))<120000)return;}
        try{JSONObject v=new JSONObject();v.put("id","notify-"+UUID.randomUUID());v.put("fingerprint",fingerprint);v.put("source",source);v.put("body",body);v.put("amount",amount);v.put("time",time);
            JSONArray next=new JSONArray();next.put(v);for(int i=0;i<Math.min(old.length(),99);i++)next.put(old.get(i));prefs(c).edit().putString("items",next.toString()).apply();
        }catch(Exception ignored){}
    }
    static synchronized void remove(Context c,String id){JSONArray old=list(c),next=new JSONArray();for(int i=0;i<old.length();i++){JSONObject v=old.optJSONObject(i);if(v!=null&&!id.equals(v.optString("id")))next.put(v);}prefs(c).edit().putString("items",next.toString()).apply();}
    static synchronized void clear(Context c){prefs(c).edit().remove("items").apply();}
}
