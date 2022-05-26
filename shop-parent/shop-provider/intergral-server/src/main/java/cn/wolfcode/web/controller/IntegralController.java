package cn.wolfcode.web.controller;

import cn.wolfcode.common.web.Result;
import cn.wolfcode.domain.OperateIntergralVo;
import cn.wolfcode.service.IUsableIntegralService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;


@RestController
@RequestMapping("/intergral")
public class IntegralController {
    @Autowired
    private IUsableIntegralService usableIntegralService;

    @RequestMapping("/pay")
    public Result<Boolean> pay(@RequestBody OperateIntergralVo vo){
        boolean success = usableIntegralService.pay(vo);
        return Result.success(success);
    }
    @RequestMapping("/refund")
    public Result<Boolean> refund(@RequestBody OperateIntergralVo vo){
        boolean success = usableIntegralService.refund(vo);
        return Result.success(success);
    }
}
