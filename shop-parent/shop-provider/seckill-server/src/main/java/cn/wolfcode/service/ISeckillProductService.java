package cn.wolfcode.service;

import cn.wolfcode.domain.SeckillProduct;
import cn.wolfcode.domain.SeckillProductVo;

import java.util.List;


public interface ISeckillProductService {
	/**
	 * 根据秒杀场次查询秒杀数据集合
	 * @param time
	 * @return
	 */
	List<SeckillProduct> queryTime(Integer time);

	/**
	 * 根据秒杀场次去 redis查询秒杀数据 VO 集合
	 * @param time
	 * @return
	 */
	List<SeckillProductVo> queryByTime(Integer time);

	/**
	 * 根据秒杀场次和秒杀id去 redis查询对应的商品信息
	 * @param time
	 * @param seckillId
	 * @return
	 */
	SeckillProductVo find(Integer time, Long seckillId);

	/**
	 * 对应秒杀商品库存 -1
	 * @param seckillId
	 * @return
	 */
	boolean decrStock(Long seckillId);

	/**
	 * 回补预库存
	 * @param seckillId
	 * @param time
	 */
	void syncRedisStock(Long seckillId, Integer time);

	/**
	 * 回补真实库存
	 * @param seckillId
	 */
	boolean incrStock(Long seckillId);

	/**
	 * 修改订单状态
	 * @param orderNo
	 * @param status
	 * @return
	 */
	boolean changeOrderStatus(String orderNo, Integer status);
}
