package cn.wolfcode.service;

import cn.wolfcode.domain.Product;

import java.util.List;


public interface IProductService {
	/**
	 * 根据 id集合查询商品集合
	 * @return
	 * @param ids
	 */
	List<Product> queryByIds(List<Long> ids);
}
