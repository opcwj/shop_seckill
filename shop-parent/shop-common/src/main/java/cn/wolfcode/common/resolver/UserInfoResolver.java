package cn.wolfcode.common.resolver;

import cn.wolfcode.common.anno.ResolveByDefine;
import cn.wolfcode.common.domain.UserInfo;
import cn.wolfcode.redis.CommonRedisKey;
import com.alibaba.fastjson.JSON;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.MethodParameter;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import javax.servlet.http.HttpServletRequest;

/**
 * @author Gekor
 * @date Create on 2021/10/17 11:06
 */

public class UserInfoResolver implements HandlerMethodArgumentResolver {
	@Autowired
	private StringRedisTemplate redisTemplate;

	@Override
	public boolean supportsParameter(MethodParameter methodParameter) {
		return methodParameter.getParameterType() == UserInfo.class && methodParameter.hasParameterAnnotation(ResolveByDefine.class);
	}

	@Override
	public Object resolveArgument(MethodParameter methodParameter, ModelAndViewContainer modelAndViewContainer,
								  NativeWebRequest nativeWebRequest, WebDataBinderFactory webDataBinderFactory) throws Exception {
		HttpServletRequest req = (HttpServletRequest) nativeWebRequest;
		String token = req.getHeader("token");
		if (token != null) {
			String strObj = redisTemplate.opsForValue().get(CommonRedisKey.USER_TOKEN.getRealKey(token));
			return JSON.parseObject(strObj, UserInfo.class);
		}

		return null;
	}
}
