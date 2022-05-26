package cn.wolfcode.feign.fallback;

import cn.wolfcode.common.web.Result;
import cn.wolfcode.domain.PayVo;
import cn.wolfcode.domain.RefundVo;
import cn.wolfcode.feign.AlipayFeignApi;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * @author Gekor
 * @date Create on 2021/10/22 22:24
 */
@Component
public class AlipayFeignFallback implements AlipayFeignApi {
	@Override
	public Result<String> payOnline(PayVo vo) {
		return null;
	}

	@Override
	public Result<Boolean> refund(RefundVo vo) {
		return null;
	}

	@Override
	public Result<Boolean> rsaCheck(Map<String, String> params) {
		return null;
	}
}
