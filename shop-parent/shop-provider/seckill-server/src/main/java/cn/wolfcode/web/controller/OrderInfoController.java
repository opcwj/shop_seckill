package cn.wolfcode.web.controller;

import cn.wolfcode.common.domain.UserInfo;
import cn.wolfcode.common.exception.BusinessException;
import cn.wolfcode.common.web.Result;
import cn.wolfcode.common.web.anno.RequireLogin;
import cn.wolfcode.domain.OrderInfo;
import cn.wolfcode.service.IOrderInfoService;
import cn.wolfcode.service.ISeckillProductService;
import cn.wolfcode.util.UserUtil;
import cn.wolfcode.web.msg.SeckillCodeMsg;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;


@RestController
@RequestMapping("/order")
@Slf4j
public class OrderInfoController {
    @Autowired
    private ISeckillProductService seckillProductService;
    @Autowired
    private StringRedisTemplate redisTemplate;
    @Autowired
    private RocketMQTemplate rocketMQTemplate;
    @Autowired
    private IOrderInfoService orderInfoService;

    @RequestMapping("/doSeckill")
    @RequireLogin
    public Result<String> doSeckill(Long seckillId, Integer time, HttpServletRequest req){
        return Result.success(orderInfoService.doSeckill(seckillId, time, req));
    }

    @RequestMapping("/find")
    @RequireLogin
    public Result<OrderInfo> find(String orderNo, HttpServletRequest request){
        if (StringUtils.isEmpty(orderNo)) {
            throw new BusinessException(SeckillCodeMsg.OPT_ERROR);
        }

        OrderInfo orderInfo = orderInfoService.find(orderNo);
        if (orderInfo == null) {
            // 订单编号是伪造的
            throw new BusinessException(SeckillCodeMsg.OPT_ERROR);
        }
        String token = request.getHeader("token");
        UserInfo user = UserUtil.getUser(redisTemplate, token);
        if (!user.getPhone().equals(orderInfo.getUserId())) {
            // 用户只能看见自己的订单信息
            throw new BusinessException(SeckillCodeMsg.OPT_ERROR);
        }
        return Result.success(orderInfo);

  /*    从redis获取用户数据，需要使用canal使Redis数据和MySQL保持一致
        String orderKey = SeckillRedisKey.SECKILL_ORDER_HASH.getPrefix();
        Object orderJsonStr = redisTemplate.opsForHash().get(orderKey, orderNo);
        OrderInfo orderInfo = JSON.parseObject(orderJsonStr.toString(), OrderInfo.class);   */
    }
}
