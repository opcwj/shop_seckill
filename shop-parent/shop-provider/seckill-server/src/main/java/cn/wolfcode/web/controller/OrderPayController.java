package cn.wolfcode.web.controller;


import cn.wolfcode.common.domain.UserInfo;
import cn.wolfcode.common.exception.BusinessException;
import cn.wolfcode.common.web.Result;
import cn.wolfcode.domain.OrderInfo;
import cn.wolfcode.domain.PayLog;
import cn.wolfcode.feign.AlipayFeignApi;
import cn.wolfcode.service.IOrderInfoService;
import cn.wolfcode.util.UserUtil;
import cn.wolfcode.web.msg.SeckillCodeMsg;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;


@RestController
@RequestMapping("/orderPay")
@RefreshScope
public class OrderPayController {
    @Value("${pay.frontEndPayUrl}")
    private String frontEndPayUrl;
    @Autowired
    private IOrderInfoService orderInfoService;
    @Autowired
    private StringRedisTemplate redisTemplate;
    @Autowired
    private AlipayFeignApi alipayFeignApi;

    /**
     * 支付宝异步回调
     * @param params
     * @return
     */
    @RequestMapping("/notify_url")
    public void notifyUrl(@RequestParam Map<String, String> params, HttpServletResponse resp) throws IOException {
        // 调用支付服务的验签接口进行验签操作
        Result<Boolean> ret = alipayFeignApi.rsaCheck(params);

        if (ret != null && !ret.hasError()) {
            // 验签成功，执行异步回调逻辑
            if (ret.getData()) {
                orderInfoService.paySuccess(params.get("out_trade_no"));
                resp.getWriter().write("success");
            } else {
                resp.sendRedirect("/50x.html");
            }
        }
        throw new BusinessException(SeckillCodeMsg.OPT_ERROR);
    }

    /**
     * 支付宝同步回调
     * @param params
     * @return
     */
    @RequestMapping("/return_url")
    public void returnUrl(@RequestParam Map<String, String> params, HttpServletResponse resp) throws IOException {
        // 调用支付服务的验签接口进行验签操作
        Result<Boolean> ret = alipayFeignApi.rsaCheck(params);

        if (ret != null && !ret.hasError()) {
            // 验签成功，重定向到订单详情界面，失败跳转到错误界面
            if (ret.getData()) {
                resp.sendRedirect(frontEndPayUrl+params.get("out_trade_no"));
            } else {
                resp.sendRedirect("/50x.html");
            }
        }
        throw new BusinessException(SeckillCodeMsg.OPT_ERROR);
    }

    @RequestMapping("/alipay")
    public Result<String> alipay(String orderNo, int type){
        //1.参数校验
        if (StringUtils.isEmpty(orderNo) || StringUtils.isEmpty(type + "")) {
            throw new BusinessException(SeckillCodeMsg.OPT_ERROR);
        }
        //2.支付类型判断
        if (PayLog.PAY_TYPE_ONLINE == type) {
            //在线支付
            String formString = orderInfoService.payOnline(orderNo);
            return Result.success(formString);
        } else if(PayLog.PAY_TYPE_INTERGRAL == type){
            //积分支付
            boolean success = orderInfoService.payByIntegral(orderNo);
            if (!success) {
                throw new BusinessException(SeckillCodeMsg.REFUND_ERROR);
            }
            // 用 ""表示刷新当前页面
            return Result.success("");
        } else {
            throw new BusinessException(SeckillCodeMsg.OPT_ERROR);
        }
    }

    @RequestMapping("/refund")
    public Result<String> refund(String orderNo){
        //1.参数校验
        if (orderNo == null) {
            throw new BusinessException(SeckillCodeMsg.OPT_ERROR);
        }
        OrderInfo orderInfo = orderInfoService.find(orderNo);
        if (!OrderInfo.STATUS_PAID.equals(orderInfo.getStatus())) {
            throw new BusinessException(SeckillCodeMsg.OPT_ERROR);
        }
        //2.退款
        if (OrderInfo.PAYTYPE_ONLINE == orderInfo.getPayType()) {
            //在线支付退款逻辑
            boolean success = orderInfoService.refund(orderInfo, OrderInfo.PAYTYPE_ONLINE);
            if (!success) {
                throw new BusinessException(SeckillCodeMsg.REFUND_ERROR);
            }
            return Result.success("");
        } else if(OrderInfo.PAYTYPE_INTERGRAL == orderInfo.getPayType()) {
            //积分退款
            boolean success = orderInfoService.refund(orderInfo, OrderInfo.PAYTYPE_INTERGRAL);
            if (!success) {
                throw new BusinessException(SeckillCodeMsg.REFUND_ERROR);
            }
            return Result.success("");
        } else {
            throw new BusinessException(SeckillCodeMsg.OPT_ERROR);
        }
    }
}
