package cn.wolfcode.web.feign.fallback;

import cn.wolfcode.common.web.Result;
import cn.wolfcode.domain.Product;
import cn.wolfcode.web.feign.ProductFeignApi;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @author Gekor
 * @date Create on 2021/9/11 21:13
 */
@Component
public class ProductFeignFallback implements ProductFeignApi {
	@Override
	public Result<List<Product>> queryByIds(List<Long> ids) {
		return null;
	}
}
