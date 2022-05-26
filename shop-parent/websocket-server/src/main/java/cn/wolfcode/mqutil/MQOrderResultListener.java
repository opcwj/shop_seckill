package cn.wolfcode.mqutil;


import cn.wolfcode.config.WebSocketServer;
import com.alibaba.fastjson.JSON;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * @author Gekor
 * @date Create on 2021/9/19 20:20
 */
@Component
@RocketMQMessageListener(
		consumerGroup = "MQOrderResultListener",
		topic = MQConstant.ORDER_RESULT_TOPIC,
		// 消费主题下指定标签
		selectorExpression = MQConstant.ORDER_RESULT_SUCCESS_TAG + "||" + MQConstant.ORDER_RESULT_FAIL_TAG
)
@Slf4j
public class MQOrderResultListener implements RocketMQListener<OrderMQResult> {

	@SneakyThrows
	@Override
	public void onMessage(OrderMQResult orderMQResult) {
		log.info("进入消费创建订单结果消息的消费者中");
		// 睡一秒，以防浏览器和 websocket还没建立连接成功
		Thread.sleep(1000);
		/* 发送消息给浏览器 */
		WebSocketServer webSocketServer = WebSocketServer.clients.get(orderMQResult.getToken());
		if (webSocketServer == null) {
			throw new RuntimeException("未获取到 WebSocketServer对象");
		}
		// 利用 WebSocketServer对象给客户端发送消息
		webSocketServer.getSession().getBasicRemote().sendText(JSON.toJSONString(orderMQResult));
	}
}