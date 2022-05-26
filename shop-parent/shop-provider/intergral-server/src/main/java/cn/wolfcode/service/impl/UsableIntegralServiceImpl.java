package cn.wolfcode.service.impl;

import cn.wolfcode.common.exception.BusinessException;
import cn.wolfcode.domain.AccountLog;
import cn.wolfcode.domain.OperateIntergralVo;
import cn.wolfcode.domain.UsableIntegral;
import cn.wolfcode.mapper.AccountLogMapper;
import cn.wolfcode.mapper.AccountTransactionMapper;
import cn.wolfcode.mapper.UsableIntegralMapper;
import cn.wolfcode.service.IUsableIntegralService;
import cn.wolfcode.web.msg.IntergralCodeMsg;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;


@Service
public class UsableIntegralServiceImpl implements IUsableIntegralService {
    @Autowired
    private UsableIntegralMapper usableIntegralMapper;
    @Autowired
    private AccountTransactionMapper accountTransactionMapper;
    @Autowired
    private AccountLogMapper accountLogMapper;

    @Override
    @Transactional
    public boolean refund(OperateIntergralVo vo) {
        Long userId = vo.getUserId();
        Long value = vo.getValue();
        // 1.插入积分变化的记录
        AccountLog log = new AccountLog();
        log.setPkValue(vo.getPk());
        log.setInfo("退款加积分");
        log.setType(AccountLog.TYPE_INCR);
        log.setAmount(value);
        log.setGmtTime(new Date());
        accountLogMapper.insert(log);
        // 2.加积分
        int row = usableIntegralMapper.addIntergral(userId, value);
        if (row < 1){
            throw new BusinessException(IntergralCodeMsg.OP_INTERGRAL_ERROR);
        }

        return true;
    }

    @Override
    @Transactional
    public boolean pay(OperateIntergralVo vo) {
        // 1.查询用户可用积分，判断积分是否够用
        Long userId = vo.getUserId();
        UsableIntegral usableIntegral = usableIntegralMapper.find(userId);
        Long value = vo.getValue();
        if (usableIntegral.getUsableAmount() < value) {
            throw new BusinessException(IntergralCodeMsg.INTERGRAL_NOT_ENOUGH);
        }
        // 2.插入积分变化的记录
        AccountLog log = new AccountLog();
        log.setPkValue(vo.getPk());
        log.setInfo("购买商品减积分");
        log.setType(AccountLog.TYPE_DECR);
        log.setAmount(value);
        log.setGmtTime(new Date());
        accountLogMapper.insert(log);
        // 2.减积分操作
        int row = usableIntegralMapper.addIntergral(userId, -value);

        return row > 0;
    }
}
