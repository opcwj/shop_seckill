package cn.wolfcode.web.controller;

import cn.wolfcode.common.web.Result;
import cn.wolfcode.config.AlipayConfig;
import cn.wolfcode.config.AlipayProperties;
import cn.wolfcode.domain.PayVo;
import cn.wolfcode.domain.RefundVo;
import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.alipay.api.request.AlipayTradeRefundRequest;
import com.alipay.api.response.AlipayTradeRefundResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;


@RestController
@RequestMapping("/alipay")
public class AlipayController {
    @Autowired
    private AlipayClient alipayClient;
    @Autowired
    private AlipayProperties alipayProperties;

    /**
     * 调用支付宝接口完成退款
     * @param vo
     * @return
     */
    @RequestMapping("/refund")
    public Result<Boolean> refund(@RequestBody RefundVo vo) throws AlipayApiException {
        //设置请求参数
        AlipayTradeRefundRequest alipayRequest = new AlipayTradeRefundRequest();

        //商户订单号，商户网站订单系统中唯一订单号
        String out_trade_no = vo.getOutTradeNo();
        //支付宝交易号
        String trade_no = "";
        //请二选一设置
        //需要退款的金额，该金额不能大于订单金额，必填
        String refund_amount = vo.getRefundAmount();
        //退款的原因说明
        String refund_reason = vo.getRefundReason();
        //标识一次退款请求，同一笔交易多次退款需要保证唯一，如需部分退款，则此参数必传
        String out_request_no = "";

        alipayRequest.setBizContent("{\"out_trade_no\":\""+ out_trade_no +"\","
                + "\"trade_no\":\""+ trade_no +"\","
                + "\"refund_amount\":\""+ refund_amount +"\","
                + "\"refund_reason\":\""+ refund_reason +"\","
                + "\"out_request_no\":\""+ out_request_no +"\"}");

        //请求
        AlipayTradeRefundResponse execute = alipayClient.execute(alipayRequest);
        return Result.success(execute.isSuccess());
    }

    /**
     * 支付宝回调之前的验签
     * @param params
     * @return
     */
    @RequestMapping("/rsaCheck")
    public Result<Boolean> rsaCheck(@RequestBody Map<String, String> params) throws AlipayApiException {
        boolean signVerified = AlipaySignature.rsaCheckV1(params, alipayProperties.getAlipayPublicKey(),
                alipayProperties.getCharset(), alipayProperties.getSignType()); //调用SDK验证签名

        return Result.success(signVerified);
    }

    @RequestMapping("/payOnline")
    public Result<String> payOnline(@RequestBody PayVo vo) throws AlipayApiException {
        //设置请求参数
        AlipayTradePagePayRequest alipayRequest = new AlipayTradePagePayRequest();
        alipayRequest.setReturnUrl(vo.getReturnUrl());
        alipayRequest.setNotifyUrl(vo.getNotifyUrl());

        //商户订单号，商户网站订单系统中唯一订单号，必填
        String out_trade_no = vo.getOutTradeNo();
        //付款金额，必填
        String total_amount = vo.getTotalAmount();
        //订单名称，必填
        String subject = vo.getSubject();
        //商品描述，可空
        String body = vo.getBody();

        alipayRequest.setBizContent("{\"out_trade_no\":\""+ out_trade_no +"\","
                + "\"total_amount\":\""+ total_amount +"\","
                + "\"subject\":\""+ subject +"\","
                + "\"body\":\""+ body +"\","
                + "\"product_code\":\"FAST_INSTANT_TRADE_PAY\"}");
        /*      若想给BizContent增加其他可选请求参数，以增加自定义超时时间参数timeout_express来举例说明
                alipayRequest.setBizContent("{\"out_trade_no\":\""+ out_trade_no +"\","
        		+ "\"total_amount\":\""+ total_amount +"\","
        		+ "\"subject\":\""+ subject +"\","
        		+ "\"body\":\""+ body +"\","
        		+ "\"timeout_express\":\"10m\","
        		+ "\"product_code\":\"FAST_INSTANT_TRADE_PAY\"}");
                请求参数可查阅【电脑网站支付的API文档-alipay.trade.page.pay-请求参数】章节          */
        //请求
        String result = alipayClient.pageExecute(alipayRequest).getBody();
        return Result.success(result);
    }
}
