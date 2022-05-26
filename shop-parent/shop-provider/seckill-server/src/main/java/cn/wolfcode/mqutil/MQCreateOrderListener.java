package cn.wolfcode.mqutil;

import cn.wolfcode.mapper.OrderInfoMapper;
import cn.wolfcode.service.IOrderInfoService;
import cn.wolfcode.service.ISeckillProductService;
import cn.wolfcode.web.msg.SeckillCodeMsg;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

/**
 * @author Gekor
 * @date Create on 2021/9/19 20:20
 */
@Component
@RocketMQMessageListener(
		consumerGroup = "MQCreateOrderListener",
		topic = MQConstant.ORDER_PEDDING_TOPIC
)
@Slf4j
public class MQCreateOrderListener implements RocketMQListener<OrderMessage> {
	@Autowired
	private ISeckillProductService seckillProductService;
	@Autowired
	private OrderInfoMapper orderInfoMapper;
	@Autowired
	private StringRedisTemplate redisTemplate;
	@Autowired
	private RocketMQTemplate rocketMQTemplate;
	@Autowired
	private IOrderInfoService orderInfoService;

	@Override
	public void onMessage(OrderMessage orderMessage) {
		log.info("进入到创建订单队列的消费者中了");
		String token = orderMessage.getToken();
		Long seckillId = orderMessage.getSeckillId();
		Long phone = orderMessage.getUserPhone();
		Integer time = orderMessage.getTime();

		OrderMQResult ret = new OrderMQResult();
		ret.setSeckillId(seckillId);
		ret.setTime(time);
		ret.setToken(token);

		/* 完成下单逻辑 */
		String orderNo = null;
		String tag;
		try {
			orderNo = orderInfoService.seckill(time, seckillId, phone);
			ret.setOrderNo(orderNo);
			ret.setCode(SeckillCodeMsg.SECKILL_SUCCESS.getCode());
			ret.setMsg(SeckillCodeMsg.SECKILL_SUCCESS.getMsg());
			tag = MQConstant.ORDER_RESULT_SUCCESS_TAG;

			//下单成功，发送延时消息（是否超时未支付）
			rocketMQTemplate.syncSend(MQConstant.ORDER_PAY_TIMEOUT_TOPIC,
					MessageBuilder.withPayload(ret).build(), 3000, MQConstant.ORDER_PAY_TIMEOUT_DELAY_LEVEL);
		} catch (Exception e) {
			e.printStackTrace();
			ret.setCode(SeckillCodeMsg.SECKILL_ERROR.getCode());
			ret.setMsg(SeckillCodeMsg.SECKILL_ERROR.getMsg());
			tag = MQConstant.ORDER_RESULT_FAIL_TAG;
		}

		//把下单是否成功的消息给 MQ，让 websocket从 MQ取出来给浏览器返回对应信息
		rocketMQTemplate.sendOneWay(MQConstant.ORDER_RESULT_TOPIC + ":" + tag, ret);
	}
}
