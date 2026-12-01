package com.dailyledger.local;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.*;
import android.widget.*;
import android.view.ViewGroup;
import android.view.Gravity;
import org.json.*;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final String PAGE="https://appassets.androidplatform.net/ledger.html";
    private static final int PICK=100, EXPORT=101;
    private WebView web;
    private ValueCallback<Uri[]> picker;
    private String pendingExport;
    private Button inboxButton;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(18,61,55));getWindow().setNavigationBarColor(Color.rgb(18,61,55));
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(Color.rgb(18,61,55));
        LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(dp(10),0,dp(10),0);
        inboxButton=new Button(this);inboxButton.setAllCaps(false);inboxButton.setText("待记账");inboxButton.setOnClickListener(v->showInbox());
        Button settings=new Button(this);settings.setAllCaps(false);settings.setText("通知识别设置");settings.setOnClickListener(v->showCaptureSettings());
        bar.addView(inboxButton,new LinearLayout.LayoutParams(0,dp(45),1));bar.addView(settings,new LinearLayout.LayoutParams(0,dp(45),1));root.addView(bar);
        web=new WebView(this);root.addView(web,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
        WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setBlockNetworkLoads(true);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        WebView.setWebContentsDebuggingEnabled(false);
        web.addJavascriptInterface(new Bridge(),"LedgerAndroid");
        web.setWebViewClient(new WebViewClient(){
            @Override public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest r){
                if(PAGE.equals(r.getUrl().toString()))try{return new WebResourceResponse("text/html","UTF-8",getAssets().open("ledger.html"));}catch(Exception ignored){}
                return new WebResourceResponse("text/plain","UTF-8",new java.io.ByteArrayInputStream(new byte[0]));
            }
            @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return !PAGE.equals(r.getUrl().toString());}
        });
        web.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams p){
                if(picker!=null)picker.onReceiveValue(null);picker=cb;
                try{Intent intent=p.createIntent();startActivityForResult(intent,PICK);return true;}catch(Exception e){picker=null;cb.onReceiveValue(null);msg("无法打开文件选择器");return true;}
            }
        });
        web.loadUrl(PAGE);
    }
    private int dp(int x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    private void msg(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    private void refreshCount(){if(inboxButton!=null)inboxButton.setText("待记账 ("+InboxStore.list(this).length()+")");}
    @Override protected void onResume(){super.onResume();refreshCount();}
    private boolean granted(){String v=Settings.Secure.getString(getContentResolver(),"enabled_notification_listeners");if(v==null)return false;for(String x:v.split(":")){android.content.ComponentName n=android.content.ComponentName.unflattenFromString(x);if(n!=null&&getPackageName().equals(n.getPackageName()))return true;}return false;}
    private void showCaptureSettings(){
        boolean enabled=InboxStore.enabled(this);
        new AlertDialog.Builder(this).setTitle("支付通知识别")
          .setMessage("应用内监听："+(enabled?"开启":"关闭")+"\n系统通知读取权限："+(granted()?"已授权":"未授权")+"\n\n系统授权可让通知监听服务读取通知。本应用仅筛选指定购物、支付平台中匹配支付成功和明确金额的通知；候选内容保存在本机，不上传，不自动入账。最多保存100条候选，旧候选可能被淘汰。可随时关闭或撤回权限。请勿把候选列表当作完整账单。")
          .setPositiveButton(enabled?"关闭识别":"同意开启",(d,w)->{InboxStore.setEnabled(this,!enabled);if(!enabled&&!granted())openPermission();else msg(enabled?"识别已关闭":"识别已开启");})
          .setNeutralButton("系统授权设置",(d,w)->openPermission()).setNegativeButton("返回",null).show();
    }
    private void openPermission(){try{startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));}catch(Exception e){msg("请在系统设置中查找通知使用权");}}
    private void showInbox(){
        JSONArray a=InboxStore.list(this);if(a.length()==0){new AlertDialog.Builder(this).setTitle("待记账").setMessage("暂无候选账单。开启支付通知识别后，新收到的符合条件的通知会出现在这里。你也可以直接手动记账。") .setPositiveButton("识别设置",(d,w)->showCaptureSettings()).setNegativeButton("返回",null).show();return;}
        String[] labels=new String[a.length()];for(int i=0;i<a.length();i++){JSONObject v=a.optJSONObject(i);labels[i]=v==null?"未知":v.optString("source")+" · ¥"+String.format(Locale.CHINA,"%.2f",v.optLong("amount")/100.0)+" · "+new SimpleDateFormat("MM-dd HH:mm",Locale.CHINA).format(new Date(v.optLong("time")));}
        new AlertDialog.Builder(this).setTitle("待确认账单（"+a.length()+"）").setItems(labels,(d,i)->showCandidate(a.optJSONObject(i)))
          .setNeutralButton("清空候选",(d,w)->new AlertDialog.Builder(this).setMessage("清空所有候选通知？已保存账单不受影响。").setPositiveButton("清空",(dd,ww)->{InboxStore.clear(this);refreshCount();}).setNegativeButton("取消",null).show()).setNegativeButton("返回",null).show();
    }
    private void showCandidate(JSONObject v){if(v==null)return;String id=v.optString("id"),date=new SimpleDateFormat("yyyy-MM-dd",Locale.CHINA).format(new Date(v.optLong("time")));
        new AlertDialog.Builder(this).setTitle(v.optString("source")+" · 待核对").setMessage(v.optString("body")+"\n\n通知可能重复或不完整。请核对付款金额、日期、商户以及是否已手动记账。")
          .setPositiveButton("归类并记账",(d,w)->{try{v.put("date",date);}catch(Exception ignored){}web.evaluateJavascript("openNativeCandidate("+JSONObject.quote(v.toString())+")",null);})
          .setNeutralButton("忽略候选",(d,w)->{InboxStore.remove(this,id);refreshCount();}).setNegativeButton("取消",null).show();
    }
    public final class Bridge {
        @JavascriptInterface public void acknowledge(String id){if(id!=null&&id.startsWith("notify-")){InboxStore.remove(MainActivity.this,id);runOnUiThread(()->refreshCount());}}
        @JavascriptInterface public void exportFile(String name,String data,String mime){runOnUiThread(()->{
            if(pendingExport!=null){msg("已有文件正在导出");return;}if(data==null||data.length()>15_000_000){msg("文件过大，无法导出");return;}
            pendingExport=data;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(mime!=null&&mime.startsWith("text/csv")?"text/csv":"application/json");i.putExtra(Intent.EXTRA_TITLE,name);
            try{startActivityForResult(i,EXPORT);}catch(Exception e){pendingExport=null;msg("无法打开保存位置");}
        });}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);
        if(request==PICK){if(picker!=null){picker.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result,data));picker=null;}}
        else if(request==EXPORT){String payload=pendingExport;pendingExport=null;if(result==RESULT_OK&&data!=null&&data.getData()!=null&&payload!=null){Uri uri=data.getData();new Thread(()->{boolean ok=false;try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){if(out!=null){out.write(payload.getBytes(StandardCharsets.UTF_8));ok=true;}}catch(Exception e){}final boolean success=ok;runOnUiThread(()->msg(success?"文件已保存":"保存失败，请重试"));}).start();}}
    }
    @Override public void onBackPressed(){web.evaluateJavascript("document.getElementById('modal').innerHTML ? (closeModal(),true) : false",r->{if(!"true".equals(r))new AlertDialog.Builder(this).setMessage("退出日常账本？已保存数据仍在本机。").setPositiveButton("退出",(d,w)->finish()).setNegativeButton("继续记账",null).show();});}
    @Override protected void onDestroy(){if(picker!=null){picker.onReceiveValue(null);picker=null;}if(web!=null){web.removeJavascriptInterface("LedgerAndroid");web.destroy();}super.onDestroy();}
}
