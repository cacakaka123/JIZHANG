import com.dailyledger.local.PaymentRules;
public class PaymentRulesTest {
    static void check(String pkg,String text,long expected){long x=PaymentRules.amount(pkg,text);if(x!=expected)throw new AssertionError(text+": expected "+expected+", got "+x);}
    public static void main(String[] args){String w="com.tencent.mm", a="com.eg.android.AlipayGphone";
        check(w,"支付成功\n支付金额：￥85.60",8560);
        check(a,"付款成功\n¥1,299.99",129999);
        check(w,"支付成功 12元",1200);
        check(w,"退款成功 ¥30.00",0);
        check(w,"支付失败 ¥30.00",0);
        check(w,"待付款 ¥30.00",0);
        check(w,"收款成功 ¥30.00",0);
        check(w,"支付成功 ¥30.00 优惠金额 ¥5.00",0);
        check(w,"支付成功",0);
        check("unknown","支付成功 ¥30.00",0);
        check(w,"支付成功 ¥0.00",0);
        check(w,"支付成功 ¥30.00\n付款金额：30.00",3000);
        System.out.println("12 payment rule tests passed");
    }
}
