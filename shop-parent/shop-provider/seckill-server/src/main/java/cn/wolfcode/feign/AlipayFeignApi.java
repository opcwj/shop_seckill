package cn.wolfcode.feign;

import cn.wolfcode.common.web.Result;
import cn.wolfcode.domain.PayVo;
import cn.wolfcode.domain.RefundVo;
import cn.wolfcode.feign.fallback.AlipayFeignFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.Map;

/**
 * @author Gekor
 * @date Create on 2021/10/22 22:17
 */
@FeignClient(name = "pay-service", fallback = AlipayFeignFallback.class)
public interface AlipayFeignApi {
	@RequestMapping("/alipay/payOnline")
	public Result<String> payOnline(@RequestBody PayVo vo);
	@RequestMapping("/alipay/rsaCheck")
	public Result<Boolean> rsaCheck(@RequestBody Map<String, String> params);

	/**
	 * 调用支付宝接口完成退款
	 * @param vo
	 * @return
	 */
	@RequestMapping("/alipay/refund")
	public Result<Boolean> refund(@RequestBody RefundVo vo);
}
