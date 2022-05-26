package cn.wolfcode.redis;

import lombok.Getter;

import java.util.concurrent.TimeUnit;

/**

 */
@Getter
public enum SeckillRedisKey {
    SECKILL_PRODUCT_LIST("seckillProductList:"),    //秒杀商品VO集合的 key前缀（hash结构）
    SECKILL_ORDER_HASH("seckillOrderHash"),         //秒杀订单信息 HashKey
    SECKILL_STOCK_COUNT_HASH("seckillStockCount:"),
    USER_HAS_ORDERED_HASH("userHasOrderedHash:");   //重复下单标识
    SeckillRedisKey(String prefix, TimeUnit unit, int expireTime){
        this.prefix = prefix;
        this.unit = unit;
        this.expireTime = expireTime;
    }
    SeckillRedisKey(String prefix){
        this.prefix = prefix;
    }
    public String getRealKey(String key){
        return this.prefix+key;
    }
    private String prefix;
    private TimeUnit unit;
    private int expireTime;
}
