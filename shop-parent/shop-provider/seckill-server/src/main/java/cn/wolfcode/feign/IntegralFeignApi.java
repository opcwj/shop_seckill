package cn.wolfcode.feign;

import cn.wolfcode.common.web.Result;
import cn.wolfcode.domain.OperateIntergralVo;
import cn.wolfcode.feign.fallback.IntegralFeignFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * @author Gekor
 * @date Create on 2021/10/24 9:40
 */
@FeignClient(name = "intergral-service", fallback = IntegralFeignFallback.class)
public interface IntegralFeignApi {
	@RequestMapping("/intergral/pay")
	public Result<Boolean> pay(@RequestBody OperateIntergralVo vo);
	@RequestMapping("/intergral/refund")
	public Result<Boolean> refund(@RequestBody OperateIntergralVo vo);
}
