package cn.wolfcode.mqutil;

import cn.wolfcode.service.IOrderInfoService;
import cn.wolfcode.service.impl.OrderInfoSeviceImpl;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * @author Gekor
 * @date Create on 2021/10/17 19:26
 */
@Component
@RocketMQMessageListener(
		consumerGroup = "MQModifyLocalFlagListener",
		topic = MQConstant.MAKE_lOCAL_STOCK_OVER_FALSE_TOPIC,
		messageModel = MessageModel.BROADCASTING
)
@Slf4j
public class MQModifyLocalFlagListener implements RocketMQListener<Long> {
	@Autowired
	private IOrderInfoService orderInfoService;

	@Override
	public void onMessage(Long secKillId) {
		log.info("进入到修改本地标识为false的消费者中！");
		orderInfoService.modifyLocalFlag(secKillId, false);
	}
}
