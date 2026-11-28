package com.finance.model;

import java.math.BigDecimal;

import lombok.Data;

@Data
public class DailyTradingCalender {

	private String tradeId;
	private BigDecimal netPL;
	private Long  totalTrades;
	private Long  profitTrades;
	private Long  lossTrades;
	private String tradeDate;
}
