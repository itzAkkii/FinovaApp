package com.finance.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.finance.entity.FinTradingDetails;

@Repository
public interface FinTradingRepository extends JpaRepository<FinTradingDetails, String> {

	@Query(value = "SELECT * FROM FIN_TRADING_DETAILS WHERE USER_ID = :userId ORDER BY ENTRY_DATE DESC, ENTRY_TIME DESC LIMIT 10", nativeQuery = true)
	List<FinTradingDetails> findTop10RecentTrades(@Param("userId") String userId);

	@Query(value = "SELECT * FROM FIN_TRADING_DETAILS WHERE USER_ID = :userId ORDER BY ENTRY_DATE DESC, ENTRY_TIME DESC", nativeQuery = true)
	List<FinTradingDetails> getTradeList(@Param("userId") String userId);

	@Query(value = "SELECT * FROM FIN_TRADING_DETAILS WHERE USER_ID = :customerId AND EXTRACT(YEAR FROM TO_DATE(ENTRY_DATE, 'YYYY-MM-DD')) = :year AND EXTRACT(MONTH FROM TO_DATE(ENTRY_DATE, 'YYYY-MM-DD')) = :month ORDER BY TO_DATE(ENTRY_DATE, 'YYYY-MM-DD') DESC, ENTRY_TIME DESC", nativeQuery = true)
	List<FinTradingDetails> getMonthlyTradeReport(@Param("customerId") String customerId, @Param("year") int year,
			@Param("month") int month);

	@Query(value = "SELECT ENTRY_DATE, COALESCE(SUM(CAST(NETPL AS NUMERIC)), 0) AS DAILY_PROFIT_LOSS, "
			+ "COUNT(*) AS TOTAL_TRADES, " + "COUNT(CASE WHEN CAST(NETPL AS NUMERIC) > 0 THEN 1 END) AS PROFIT_TRADES, "
			+ "COUNT(CASE WHEN CAST(NETPL AS NUMERIC) < 0 THEN 1 END) AS LOSS_TRADES "
			+ "FROM FIN_TRADING_DETAILS WHERE USER_ID = :userId AND ENTRY_DATE LIKE :monthPrefix "
			+ "GROUP BY ENTRY_DATE ORDER BY ENTRY_DATE", nativeQuery = true)
	List<Object[]> fetchMonthlyTradingCalendar(@Param("userId") String userId,
			@Param("monthPrefix") String monthPrefix);
}
