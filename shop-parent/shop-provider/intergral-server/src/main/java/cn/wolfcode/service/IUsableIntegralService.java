package cn.wolfcode.service;

import cn.wolfcode.domain.OperateIntergralVo;

public interface IUsableIntegralService {
	/**
	 * 积分支付扣积分的业务逻辑
	 * @param vo
	 * @return
	 */
	boolean pay(OperateIntergralVo vo);

	/**
	 * 积分退款加积分业务逻辑
	 * @param vo
	 * @return
	 */
	boolean refund(OperateIntergralVo vo);
}
