package cn.wolfcode.mqutil;

import cn.wolfcode.service.ISeckillProductService;
import cn.wolfcode.web.msg.SeckillCodeMsg;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * @author Gekor
 * @date Create on 2021/10/17 17:05
 */
@Component
@RocketMQMessageListener(
		consumerGroup = "MQOrderFailListener",
		topic = MQConstant.ORDER_RESULT_TOPIC,
		selectorExpression = MQConstant.ORDER_RESULT_FAIL_TAG
)
@Slf4j
public class MQOrderFailListener implements RocketMQListener<OrderMQResult> {
	@Autowired
	private ISeckillProductService seckillProductService;
	@Autowired
	private StringRedisTemplate redisTemplate;
	@Autowired
	private RocketMQTemplate rocketMQTemplate;

	@Override
	public void onMessage(OrderMQResult message) {
		log.info("进入到创建订单失败消息的消费者中");

		if (message != null) {
			Long seckillId = message.getSeckillId();
			Integer time = message.getTime();

			// 回补预库存：查询真实库存覆盖原来的预库存
			seckillProductService.syncRedisStock(seckillId, time);

			// 修改本地标识，注意秒杀服务一般是有集群的，要修改所有秒杀服务的本地标识，需要用到 MQ的广播消费模式
			// 发送消息到 MQ，每个秒杀服务都来消费
			rocketMQTemplate.sendOneWay(MQConstant.MAKE_lOCAL_STOCK_OVER_FALSE_TOPIC, seckillId);
		}
	}
}
