package com.dailyledger.local;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Collections;

/** Conservative local candidate detection. Never posts a transaction automatically. */
public final class PaymentRules {
    private static final Map<String,String> APPS;
    static { Map<String,String> m = new HashMap<>();
        m.put("com.tencent.mm","微信"); m.put("com.eg.android.AlipayGphone","支付宝");
        m.put("com.sankuai.meituan","美团"); m.put("com.ss.android.ugc.aweme","抖音");
        m.put("com.taobao.idlefish","闲鱼"); m.put("com.MobileTicket","12306");
        m.put("com.htinns","华住会"); m.put("com.taobao.taobao","淘宝"); m.put("com.jingdong.app.mall","京东");
        APPS=Collections.unmodifiableMap(m); }
    private static final Pattern POS=Pattern.compile("支付成功|付款成功|消费成功|扣款成功|交易成功|已支付|已付款|支付完成|付款完成|成功支付|成功付款");
    private static final Pattern NEG=Pattern.compile("退款|收款成功|到账|支付失败|付款失败|未支付|待支付|待付款|验证码|优惠券|转入|转账|红包|还款|充值成功|取消|免密支付已开通");
    private static final Pattern AMOUNT=Pattern.compile("(?:实付金额|实付|付款金额|支付金额|交易金额|消费金额|扣款金额|金额)\\s*[:：]?\\s*[¥￥]?\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)(?![0-9.])|[¥￥]\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)(?![0-9.])|([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s*元");
    public static String source(String pkg){ return APPS.get(pkg); }
    public static long amount(String pkg,String text){
        if(source(pkg)==null||text==null||!POS.matcher(text).find()||NEG.matcher(text).find()) return 0;
        Matcher m=AMOUNT.matcher(text); long found=0;
        while(m.find()) { String raw=m.group(1)!=null?m.group(1):m.group(2)!=null?m.group(2):m.group(3);
            try { long v=new BigDecimal(raw.replace(",","")).movePointRight(2).longValueExact();
                if(v<=0||v>100000000L||(found!=0&&found!=v))return 0; found=v;
            } catch(ArithmeticException|NumberFormatException e){return 0;}
        } return found;
    }
}
