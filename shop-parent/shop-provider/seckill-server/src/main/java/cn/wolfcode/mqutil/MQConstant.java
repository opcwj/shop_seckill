package cn.wolfcode.mqutil;


public class MQConstant {
    //创建订单消息队列
    public static final String ORDER_PEDDING_TOPIC = "ORDER_PEDDING_TOPIC";
    //创建订单结果
    public static final String ORDER_RESULT_TOPIC = "ORDER_RESULT_TOPIC";
    //订单超时取消
    public static final String ORDER_PAY_TIMEOUT_TOPIC = "ORDER_PAY_TIMEOUT_TOPIC";
    //设置本地标识为有库存
    public static final String MAKE_lOCAL_STOCK_OVER_FALSE_TOPIC = "MAKE_lOCAL_STOCK_OVER_FALSE_TOPIC";
    //订单创建成功Tag
    public static final String ORDER_RESULT_SUCCESS_TAG = "SUCCESS";
    //订单创建成失败Tag
    public static final String ORDER_RESULT_FAIL_TAG = "FAIL";
    //延迟消息等级: 5s
    public static final int ORDER_PAY_TIMEOUT_DELAY_LEVEL = 5;
}
