package cn.wolfcode.service.impl;

import cn.wolfcode.domain.SeckillProduct;
import cn.wolfcode.domain.SeckillProductVo;
import cn.wolfcode.mapper.OrderInfoMapper;
import cn.wolfcode.mapper.SeckillProductMapper;
import cn.wolfcode.redis.SeckillRedisKey;
import cn.wolfcode.service.ISeckillProductService;
import com.alibaba.fastjson.JSON;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;


@Service
@Slf4j
public class SeckillProductServiceImpl implements ISeckillProductService {
    @Autowired
    private SeckillProductMapper seckillProductMapper;
    @Autowired
    private OrderInfoMapper orderInfoMapper;
    @Autowired
    private StringRedisTemplate redisTemplate;
    @Autowired
    private RocketMQTemplate rocketMQTemplate;


    @Override
    public boolean changeOrderStatus(String orderNo, Integer status) {
        int row = orderInfoMapper.updateCancelStatus(orderNo, status);
        return row > 0;
    }

    @Override
    public boolean incrStock(Long seckillId) {
        int row = seckillProductMapper.incrStock(seckillId);
        return row > 0;
    }

    @Override
    public void syncRedisStock(Long seckillId, Integer time) {
        int stock = seckillProductMapper.getStockCount(Long.valueOf(seckillId));
        String readyStockKey= SeckillRedisKey.SECKILL_STOCK_COUNT_HASH.getRealKey(time.toString());
        redisTemplate.opsForHash().put(readyStockKey, seckillId.toString(), stock+"");
        log.info("预库存回补完成！");
    }

    @Override
    public boolean decrStock(Long seckillId) {
        int row = seckillProductMapper.decrStock(seckillId);
        return row > 0;
    }

    @Override
    public SeckillProductVo find(Integer time, Long seckillId) {
        String key = SeckillRedisKey.SECKILL_PRODUCT_LIST.getRealKey(time.toString());
        Object voJson = redisTemplate.opsForHash().get(key, seckillId.toString());

        return JSON.parseObject(voJson.toString(), SeckillProductVo.class);
    }

    @Override
    public List<SeckillProductVo> queryByTime(Integer time) {
        List<Object> voJsonList = redisTemplate.opsForHash().values(SeckillRedisKey.SECKILL_PRODUCT_LIST.getRealKey(time.toString()));
        return voJsonList.stream().map(obj -> JSON.parseObject(obj.toString(), SeckillProductVo.class)).collect(Collectors.toList());
    }

    @Override
    public List<SeckillProduct> queryTime(Integer time) {
        return seckillProductMapper.queryCurrentlySeckillProduct(time);
    }
}
