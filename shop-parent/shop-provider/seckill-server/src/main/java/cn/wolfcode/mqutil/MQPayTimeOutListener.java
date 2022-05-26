package cn.wolfcode.mqutil;

import cn.wolfcode.common.exception.BusinessException;
import cn.wolfcode.service.IOrderInfoService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * @author Gekor
 * @date Create on 2021/10/18 9:50
 */
@Component
@RocketMQMessageListener(
		consumerGroup = "MQPayTimeOutListener",
		topic = MQConstant.ORDER_PAY_TIMEOUT_TOPIC
)
@Slf4j
public class MQPayTimeOutListener implements RocketMQListener<OrderMQResult> {
	@Autowired
	private IOrderInfoService orderInfoService;

	@Override
	public void onMessage(OrderMQResult message) {
		log.info("进入到超时未支付，取消订单的消费者中");

		// 执行超时未支付，取消订单逻辑
		if (message != null) {
			try {
				orderInfoService.cancelOrder(message.getOrderNo(), message.getSeckillId(), message.getTime());
			} catch (Exception e) {
				e.printStackTrace();
				//超时取消订单的时候没有更新到订单状态(可能刚好支付和超时取消碰在一块),通过mq发送消息到某个队列，通知客服人员检查订单状态(人工处理)
			}
		}
	}
}
