package cn.wolfcode.service;


import cn.wolfcode.domain.OrderInfo;

import javax.servlet.http.HttpServletRequest;

/**

 */
public interface IOrderInfoService {
	/**
	 * 判断秒杀合法性，发消息给MQ去异步下单
	 * @param seckillId
	 * @param time
	 * @param req
	 * @return
	 */
	String doSeckill(Long seckillId, Integer time, HttpServletRequest req);

	/**
	 * 执行秒杀核心业务逻辑
	 * @param time
	 * @param seckillId
	 * @param phone
	 * @return
	 */
	String seckill(Integer time, Long seckillId, Long phone);

	/**
	 * 执行超时未支付，取消订单逻辑
	 * @param orderNo
	 * @param seckillId
	 * @param time
	 */
	void cancelOrder(String orderNo, Long seckillId, Integer time);

	/**
	 * 修改某秒杀商品库存是否耗尽的本地标识
	 * @param secKillId
	 * @param b
	 */
	void modifyLocalFlag(Long secKillId, boolean b);

	/**
	 * 根据订单编号去数据库查找订单
	 * @param orderNo
	 * @return
	 */
	OrderInfo find(String orderNo);

	/**
	 * 在线支付
	 * @param orderNO
	 * @return
	 */
	String payOnline(String orderNO);

	/**
	 * 支付成功，异步回调逻辑
	 * @param orderNo
	 */
	void paySuccess(String orderNo);

	/**
	 * 退款业务逻辑
	 * @param orderInfo
	 * @param payType
	 * @return
	 */
	boolean refund(OrderInfo orderInfo, int payType);

	/**
	 * 积分支付
	 * @param orderNo
	 * @return
	 */
	boolean payByIntegral(String orderNo);
}
