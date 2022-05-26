package cn.wolfcode.feign.fallback;

import cn.wolfcode.common.web.Result;
import cn.wolfcode.domain.OperateIntergralVo;
import cn.wolfcode.feign.IntegralFeignApi;
import org.springframework.stereotype.Component;

/**
 * @author Gekor
 * @date Create on 2021/10/24 9:46
 */
@Component
public class IntegralFeignFallback implements IntegralFeignApi {
	@Override
	public Result<Boolean> pay(OperateIntergralVo vo) {
		return null;
	}

	@Override
	public Result<Boolean> refund(OperateIntergralVo vo) {
		return null;
	}
}
