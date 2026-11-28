package com.finance.interceptor;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.finance.entity.FinovaUserDetails;
import com.finance.exception.FinovaException;
import com.finance.service.CustomerService;
import com.finance.utils.FinovaUtil;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class FinInterceptor implements HandlerInterceptor {

	private final CustomerService customerService;

	public FinInterceptor(CustomerService customerService) {
		this.customerService = customerService;
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
		log.debug("<<===== FinInterceptor Called =====>>");

		String path = request.getRequestURI().substring(request.getContextPath().length());
		boolean isGet = "GET".equalsIgnoreCase(request.getMethod());

		FinovaUserDetails user = null;
		try {
			user = customerService.getFinovaUser();
		} catch (FinovaException e) {
			if (!FinovaUtil.SESSION_EXPIRED_CODES.contains(e.getErrorCode())) {
				throw e;
			}
		}

		if (user == null) {
			String accept = request.getHeader("Accept");
			boolean isBrowserPage = isGet && accept != null && accept.contains("text/html");

			if (isBrowserPage) {
				response.sendRedirect(request.getContextPath() + FinovaUtil.SESSION_EXPIRED_URL);
				return false;
			}
			throw new FinovaException("FIN2001");
		}

		boolean isTrading = FinovaUtil.TRADING_PATHS.contains(path) || path.startsWith(FinovaUtil.BASE + "/trading/");
		if (!isTrading || customerService.isKycApproved()) {
			return true;
		}

		if (isGet && FinovaUtil.TRADING_PAGES.contains(path)) {
			response.sendRedirect(request.getContextPath() + "/customer/home");
			return false;
		}

		throw new FinovaException("FIN1025");
	}
}