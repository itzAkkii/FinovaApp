package com.finance.utils;

import java.util.Set;

import org.springframework.stereotype.Component;

@Component
public class FinovaUtil {

	public static final String ACTIVE_STATUS = "ACTIVE";
	public static final String INACTIVE_STATUS = "IN-ACTIVE";


	public static final String SUCCESS_RESP_MESSAGE = "SUCCESS";
	public static final String SUCCESS_RESP_CODE = "FIN0000";
	public static final String FAILED_RESP_MESSAGE = "FAIL";
	public static final String FAILED_RESP_CODE = "FIN0001";

	public static final String KYC_APPROVED = "S";

	public static final Set<String> SESSION_EXPIRED_CODES = Set.of("FIN2002", "FIN2001");
	public static final String SESSION_EXPIRED_URL = "/customer/session-expired";

	public static final String BASE = "/finova/api/v1";

	public static final Set<String> TRADING_PATHS = Set.of(BASE + "/recent-trades", BASE + "/recent/trades",
			BASE + "/trading", BASE + "/trades", BASE + "/update/trades", BASE + "/all/trades");

	public static final Set<String> TRADING_PAGES = Set.of(BASE + "/recent-trades", BASE + "/trading");
}
