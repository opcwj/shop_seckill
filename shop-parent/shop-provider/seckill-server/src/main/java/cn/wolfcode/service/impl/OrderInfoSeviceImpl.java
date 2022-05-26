package cn.wolfcode.service.impl;

import cn.wolfcode.common.constants.CommonConstants;
import cn.wolfcode.common.domain.UserInfo;
import cn.wolfcode.common.exception.BusinessException;
import cn.wolfcode.common.web.CommonCodeMsg;
import cn.wolfcode.common.web.Result;
import cn.wolfcode.domain.*;
import cn.wolfcode.feign.AlipayFeignApi;
import cn.wolfcode.feign.IntegralFeignApi;
import cn.wolfcode.mapper.OrderInfoMapper;
import cn.wolfcode.mapper.PayLogMapper;
import cn.wolfcode.mapper.RefundLogMapper;
import cn.wolfcode.mqutil.MQConstant;
import cn.wolfcode.mqutil.OrderMessage;
import cn.wolfcode.redis.SeckillRedisKey;
import cn.wolfcode.service.IOrderInfoService;
import cn.wolfcode.service.ISeckillProductService;
import cn.wolfcode.util.IdGenerateUtil;
import cn.wolfcode.util.UserUtil;
import cn.wolfcode.web.msg.SeckillCodeMsg;
import com.alibaba.fastjson.JSON;
import io.seata.spring.annotation.GlobalTransactional;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.servlet.http.HttpServletRequest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.ConcurrentHashMap;

/**

 */
@Service
@Slf4j
public class OrderInfoSeviceImpl implements IOrderInfoService {
    @Value("${pay.returnUrl}")
    private String returnUrl;
    @Value("${pay.notifyUrl}")
    private String notifyUrl;
    @Autowired
    private ISeckillProductService seckillProductService;
    @Autowired
    private IOrderInfoService orderInfoService;
    @Autowired
    private OrderInfoMapper orderInfoMapper;
    @Autowired
    private StringRedisTemplate redisTemplate;
    @Autowired
    private PayLogMapper payLogMapper;
    @Autowired
    private RefundLogMapper refundLogMapper;
    @Autowired
    private RocketMQTemplate rocketMQTemplate;
    @Autowired
    private AlipayFeignApi alipayFeignApi;
    @Autowired
    private IntegralFeignApi integralFeignApi;

    /** 本地标识：用来缓存秒杀商品库存是否足够库存的标识键值对集合 */
    public static ConcurrentHashMap<Long, Boolean> isStockOver_map = new ConcurrentHashMap<>();

    @Override
    @Transactional
    public boolean payByIntegral(String orderNo) {
        OrderInfo orderInfo = find(orderNo);
        // 1.插入一条积分支付流水记录
        PayLog log = new PayLog();
        log.setPayType(PayLog.PAY_TYPE_INTERGRAL);
        log.setTotalAmount(orderInfo.getIntergral()+"");
        log.setTradeNo(orderNo);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss");
        String date = sdf.format(new Date());
        log.setNotifyTime(date);
        payLogMapper.insert(log);

        // 2.调用积分服务扣积分
        OperateIntergralVo vo = new OperateIntergralVo();
        vo.setPk(orderNo);
        vo.setValue(orderInfo.getIntergral());
        vo.setUserId(orderInfo.getUserId());
        vo.setInfo("积分购买商品");
        Result<Boolean> ret = integralFeignApi.pay(vo);

        if (ret != null && !ret.hasError()) {
            if (ret.getData()) {
                // 扣积分成功
                // 3.修改订单状态为已支付, 支付方式为积分支付
                orderInfoMapper.changePayStatus(orderNo, OrderInfo.STATUS_PAID, OrderInfo.PAYTYPE_INTERGRAL);
                return true;
            }
            return false;
        }

        return false;
    }

    @Override
    @Transactional
    @GlobalTransactional
    public boolean refund(OrderInfo orderInfo, int payType) {
        Result<Boolean> ret = null;
        String orderNo = orderInfo.getOrderNo();
        String refundAmount = orderInfo.getSeckillPrice() + "";

        // 1.记录退款流水记录
        RefundLog log = new RefundLog();
        log.setOutTradeNo(orderNo);
        log.setRefundAmount(refundAmount);
        log.setRefundReason("垃圾玩意儿");
        log.setRefundTime(new Date());
        log.setRefundType(payType);
        refundLogMapper.insert(log);

        // 2.退款操作
        if (OrderInfo.PAYTYPE_ONLINE == payType) {
            RefundVo vo = new RefundVo();
            vo.setOutTradeNo(orderNo);
            vo.setRefundAmount(refundAmount);
            vo.setRefundReason("垃圾玩意儿");

            // 远程调用支付服务进行退款
            ret = alipayFeignApi.refund(vo);
        } else if (OrderInfo.PAYTYPE_INTERGRAL == payType){
            OperateIntergralVo vo = new OperateIntergralVo();
            vo.setPk(orderNo);
            vo.setValue(orderInfo.getIntergral());
            vo.setInfo("积分退款");
            vo.setUserId(orderInfo.getUserId());

            // 调用积分服务退积分
            ret = integralFeignApi.refund(vo);
        }


        if (ret != null && !ret.hasError()) {
            if (!ret.getData()) {
                return false;
            }
            // 3.修改订单状态
            orderInfoMapper.changeRefundStatus(orderNo, OrderInfo.STATUS_REFUND);
            // 4.回补真实库存
            Long seckillId = orderInfo.getSeckillId();
            seckillProductService.incrStock(seckillId);
            // 5.回补预库存
            seckillProductService.syncRedisStock(seckillId, orderInfo.getSeckillTime());
            // 6.发消息到 MQ修改本地标识
            rocketMQTemplate.sendOneWay(MQConstant.MAKE_lOCAL_STOCK_OVER_FALSE_TOPIC, seckillId);
            return true;
        }
        return false;
    }

    @Override
    @Transactional
    public void paySuccess(String orderNo) {
        OrderInfo orderInfo = find(orderNo);
        //插入一条支付流水记录
        PayLog log = new PayLog();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss");
        String date = sdf.format(new Date());
        log.setNotifyTime(date);
        log.setTradeNo(orderNo);
        log.setTotalAmount(orderInfo.getSeckillPrice()+"");
        log.setPayType(OrderInfo.PAYTYPE_ONLINE);
        payLogMapper.insert(log);

        //修改订单状态为已支付
        orderInfoMapper.changePayStatus(orderNo, OrderInfo.STATUS_PAID, OrderInfo.PAYTYPE_ONLINE);
    }

    @Override
    public String payOnline(String orderNO) {
        OrderInfo orderInfo = find(orderNO);
        PayVo vo = new PayVo();
        vo.setSubject(orderInfo.getProductName());
        vo.setOutTradeNo(orderNO);
        vo.setBody(orderInfo.getProductName());
        vo.setTotalAmount(orderInfo.getSeckillPrice() +"");
        vo.setNotifyUrl(notifyUrl);
        vo.setReturnUrl(returnUrl);

        //调用支付服务在线支付接口
        return alipayFeignApi.payOnline(vo).getData();
    }

    @Override
    public OrderInfo find(String orderNo) {
        return orderInfoMapper.find(orderNo);
    }

    @Override
    public void modifyLocalFlag(Long secKillId, boolean b) {
        OrderInfoSeviceImpl.isStockOver_map.put(secKillId, false);
    }

    @Override
    public void cancelOrder(String orderNo, Long seckillId, Integer time) {
        // 1.查询订单状态是否是未支付状态
        OrderInfo orderInfo = orderInfoMapper.find(orderNo);
        if (!OrderInfo.STATUS_UNPAID.equals(orderInfo.getStatus())) {
            throw new BusinessException(SeckillCodeMsg.NOT_NOPAID_STATUS);
        }
        // 2.订单状态改为超时取消
        boolean success = seckillProductService.changeOrderStatus(orderNo, OrderInfo.STATUS_TIMEOUT);
        if (!success) {
            //在修改订单状态前，已经有其他请求修改了订单的状态.
            throw new BusinessException(SeckillCodeMsg.CANCEL_ORDER_ERROR);
        }
        // 3.回补真实库存
        seckillProductService.incrStock(seckillId);

        // 4.回补预库存
        seckillProductService.syncRedisStock(seckillId, time);

        // 5.修改本地标识，注意是修改集群中所有秒杀服务的本地标识，需要发送广播模式的消息
        rocketMQTemplate.sendOneWay(MQConstant.MAKE_lOCAL_STOCK_OVER_FALSE_TOPIC, seckillId);
        log.info("超时未支付，取消订单成功");
    }

    @Override
    public String doSeckill(Long seckillId, Integer time, HttpServletRequest req) {
        //参数非空判断
        if (seckillId == null || time == null){
            throw new BusinessException(CommonCodeMsg.ARGS_NOT_ALLOW_NULL);
        }

        //秒杀商品是否存在（参数是否非法）
        SeckillProductVo vo = seckillProductService.find(time, seckillId);
        if (vo == null) {
            throw new BusinessException(SeckillCodeMsg.DONT_HAVE_THIS_PRODUCT);
        }

        //秒杀时间合法性判断
        /*  if (!DateUtil.isLegalTime(new Date(), time)) {    // 开发阶段，注释掉
                throw new BusinessException(SeckillCodeMsg.SECKILL_NOT_BEGIN);
        }   */

        Boolean stockOver = isStockOver_map.get(seckillId);
        //本地标识库存没了为 true，抛库存不足异常
        if (stockOver != null && stockOver) {
            throw new BusinessException(SeckillCodeMsg.SECKILL_STOCK_OVER);
        }


        String token = req.getHeader(CommonConstants.TOKEN_NAME);
        UserInfo user = UserUtil.getUser(redisTemplate, token);
        Long phone = user.getPhone();

        //检查用户是否秒杀过此商品
        String flagKey = SeckillRedisKey.USER_HAS_ORDERED_HASH.getRealKey(time.toString());
        String flagHashKey = phone + ":" + seckillId;
        Object flag = redisTemplate.opsForHash().get(flagKey, flagHashKey);
        if (flag != null) {
            throw new BusinessException(SeckillCodeMsg.REPEAT_SECKILL);
        }

        /* 判断 redis预库存是否足够 */
        /*  方案1（不建议使用）：这种方案当高并发时，假设库存只有2，有1000个请求，会放1000个请求过去，有998个请求是失败的，没必要访问
        数据库的，效率比较低，数据库压力大。因为 redis虽然是单线程的，但是这种读操作（读取库存），每次读出来
        都是一样的，所以1000个请求都会放过去；但是我们每个请求执行 -1（写）操作，再利用 库存 < 0抛异常就可以
        限制高并发大量无效请求冲击数据库了！
          SeckillProductVo vo = seckillProductService.find(time, seckillId);
          Integer stock = vo.getStockCount();
          if (stock == null || stock <= 0) {
            throw new BusinessException(SeckillCodeMsg.SECKILL_STOCK_OVER);
          }
         */
        /* 方案2: 预库存 -1，判断是否 <0，如果成立，抛异常；可以避免高并发多个无效请求(库存量少，请求多)操作数据库
          最终redis中的预库存数可能是负数，与实际库存数不一样；我们可以给库存单独
          设计一个key，它虽然被减成负数了，但是 vo中库存数是正确的，因为vo中的库存
          数是在订单创建成功后，才执行的 -1操作
         */
        String stockKey = SeckillRedisKey.SECKILL_STOCK_COUNT_HASH.getRealKey(time.toString());
        Long remainStock = redisTemplate.opsForHash().increment(stockKey, seckillId.toString(), -1);
        if (remainStock < 0){
            //存一个此商品没有库存了的本地标识；先检查用户是否秒杀过此商品，再执行 -1操作，给用户更好体验
            isStockOver_map.put(seckillId, true);
            throw new BusinessException(SeckillCodeMsg.SECKILL_STOCK_OVER);
        }

        /* 验证通过，发送一个订单消息到 MQ */
        OrderMessage message = new OrderMessage(time, seckillId, token, phone);
        rocketMQTemplate.sendOneWay(MQConstant.ORDER_PEDDING_TOPIC, message);
        return "正在抢购中，请稍后啊...";
    }

    /** 秒杀核心业务逻辑 */
    @Override
    @Transactional
    public String seckill(Integer time, Long seckillId, Long phone) {
        //1.真实库存表t_seckill_product -1
        seckillProductService.decrStock(seckillId);
        SeckillProductVo vo = seckillProductService.find(time, seckillId);
        int remainStock = vo.getStockCount() - 1;

        //2.创建订单插入订单表
        OrderInfo order = new OrderInfo();
        order.setProductCount(remainStock);
        order.setProductId(vo.getProductId());
        order.setProductImg(vo.getProductImg());
        order.setProductName(vo.getProductName());
        order.setProductPrice(vo.getProductPrice());

        order.setCreateDate(new Date());
        order.setSeckillDate(new Date());
        order.setSeckillId(vo.getId());
        order.setSeckillPrice(vo.getSeckillPrice());
        order.setSeckillTime(vo.getTime());
        order.setIntergral(vo.getIntergral());

        order.setUserId(phone);
        String orderNo = IdGenerateUtil.get().nextId() + "";
        order.setOrderNo(orderNo);
        orderInfoMapper.insert(order);  // 可以针对插入异常 try，若有则返回下单失败消息给客户端

        //3.往 redis存一个标识，用来判断用户是否秒杀过此商品 USER_HAS_ORDERED_HASH:time   phone:seckillId  "1"
        String flagKey = SeckillRedisKey.USER_HAS_ORDERED_HASH.getRealKey(time.toString());
        String flagHashKey = phone + ":" + seckillId;
        redisTemplate.opsForHash().put(flagKey, flagHashKey, "1");

        //把订单信息存到 redis，因为是热点数据
        String orderInfoKey = SeckillRedisKey.SECKILL_ORDER_HASH.getPrefix();
        redisTemplate.opsForHash().put(orderInfoKey, orderNo, JSON.toJSONString(order));

        //4.返回订单编号
        return orderNo;
    }
}
