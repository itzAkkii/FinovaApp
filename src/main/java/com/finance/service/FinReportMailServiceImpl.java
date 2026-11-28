package com.finance.service;

import java.nio.charset.StandardCharsets;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;

import com.finance.entity.FinTradingDetails;
import com.finance.entity.FinTransactionDetails;
import com.finance.entity.FinovaUserDetails;
import com.finance.repository.FinTradingRepository;
import com.finance.repository.FinTransactionRepository;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class FinReportMailServiceImpl implements FinReportMailService {

	private final FinTransactionRepository transactionRepository;
	private final FinMailService finMailService;
	private final FinTradingRepository finTradingRepository;

	public FinReportMailServiceImpl(FinTransactionRepository transactionRepository, FinMailService finMailService,
			FinTradingRepository finTradingRepository) {
		this.transactionRepository = transactionRepository;
		this.finMailService = finMailService;
		this.finTradingRepository = finTradingRepository;
	}

	public byte[] generateMonthlyTXNReport(String customerId, int year, int month) {
		log.debug("Generating Monthly Transaction Report for Customer :: {}", customerId);

		String datePattern = "%-" + String.format("%02d", month) + "-" + year;

		log.info("Customer ID :: {}", customerId);
		log.info("Date Pattern :: {}", datePattern);

		List<FinTransactionDetails> monthlyReport = transactionRepository.getMonthlyReportByCustomer(customerId, year,
				month);
		log.info("Monthly Report Record Count :: {}", monthlyReport.size());
		if (monthlyReport == null || monthlyReport.isEmpty()) {
			log.info("No Transactions Found for Customer :: {}", customerId);
			return new byte[0];
		}

		StringBuilder csvData = new StringBuilder();

		// CSV Header
		csvData.append("Fin ID,Transaction Title,Category,Amount,Currency,")
				.append("Description,Payment Mode,Transaction ID,Date,Date & Time,")
				.append("Location,Transaction Type,Status\n");

		// CSV Data
		for (FinTransactionDetails transaction : monthlyReport) {

			csvData.append(escapeCsv(transaction.getFinTxnId())).append(",")
					.append(escapeCsv(transaction.getTransactionTitle())).append(",")
					.append(escapeCsv(transaction.getTransactionCategory())).append(",")
					.append(escapeCsv(transaction.getAmount())).append(",").append(escapeCsv(transaction.getCurrency()))
					.append(",").append(escapeCsv(transaction.getDescription())).append(",")
					.append(escapeCsv(transaction.getPaymentMode())).append(",")
					.append(escapeCsv(transaction.getTransactionId())).append(",")
					.append(escapeCsv(transaction.getDate())).append(",")
					.append(escapeCsv(transaction.getDateAndTime())).append(",")
					.append(escapeCsv(transaction.getLocation())).append(",")
					.append(escapeCsv(transaction.getTransactionType())).append(",")
					.append(escapeCsv(transaction.getStatus())).append("\n");
		}

		log.info("Monthly CSV Generated :: Customer :: {} Records :: {}", customerId, monthlyReport.size());
		return csvData.toString().getBytes(StandardCharsets.UTF_8);
	}

	public void sendMonthlyReport(FinovaUserDetails finovaUserDetails, int year, int month, String reportType) {
		byte[] report = null;

		String reportName = reportType.equalsIgnoreCase("TRANSACTIONS") ? "Transaction" : "Trading";

		if (reportType.equalsIgnoreCase("TRANSACTIONS")) {
			report = generateMonthlyTXNReport(finovaUserDetails.getUserId(), year, month);
		} else if (reportType.equalsIgnoreCase("TRADING")) {
			report = generateMonthlyTradingReport(finovaUserDetails.getUserId(), year, month);
		} else {
			log.warn("Invalid Monthly Report Type :: {}", reportType);
			return;
		}

		if (report == null || report.length == 0) {
			log.info("Monthly {} Report Skipped :: {}", reportName, finovaUserDetails.getUserId());
			return;
		}

		String monthName = Month.of(month).getDisplayName(TextStyle.FULL, Locale.ENGLISH);
		String fileName = String.format("FINOVA_%s_%s_%d.csv", reportName, monthName, year);
		String subject = String.format("FINOVA Monthly %s Report - %s %d", reportName, monthName, year);
		String message = String.format("""
				Dear %s,

				Please find attached your FINOVA monthly %s report for %s %d.

				Thank you for using FINOVA.

				Regards,
				FINOVA Support Team
				""", finovaUserDetails.getUserName(), reportName.toLowerCase(), monthName, year);

		finMailService.sendMailWithAttachment(finovaUserDetails.getEmail(), subject, message, fileName, report);
		log.info("Monthly {} Report Email Sent Successfully :: {}", reportName, finovaUserDetails.getEmail());
	}

	private byte[] generateMonthlyTradingReport(String customerId, int year, int month) {
		log.debug("Generating Monthly Trading Report for Customer :: {}", customerId);

		List<FinTradingDetails> monthlyTradingReport = finTradingRepository.getMonthlyTradeReport(customerId, year,
				month);
		if (monthlyTradingReport == null || monthlyTradingReport.isEmpty()) {
			log.info("No Trading Records Found for Customer :: {}", customerId);
			return new byte[0];
		}
		log.info("Monthly Trading Report Record Count :: {}", monthlyTradingReport.size());

		StringBuilder csvData = new StringBuilder();

		// CSV Header
		csvData.append("Trade ID,Market,Symbol,Product Type,Instrument Type,")
				.append("Direction,Entry Date,Entry Time,Entry Price,Exit Price,")
				.append("Quantity,Stop Loss,Target Price,Brokerage,Broker,")
				.append("Currency,Description,Net Profit/Loss,Status,Created At\n");

		// CSV Data
		for (FinTradingDetails trade : monthlyTradingReport) {
			csvData.append(escapeCsv(trade.getTradeId())).append(",").append(escapeCsv(trade.getMarket())).append(",")
					.append(escapeCsv(trade.getSymbol())).append(",").append(escapeCsv(trade.getProductType()))
					.append(",").append(escapeCsv(trade.getInstrumentType())).append(",")
					.append(escapeCsv(trade.getDirection())).append(",").append(escapeCsv(trade.getEntryDate()))
					.append(",").append(escapeCsv(trade.getEntryTime())).append(",")
					.append(escapeCsv(trade.getEntryPrice())).append(",").append(escapeCsv(trade.getExitPrice()))
					.append(",").append(escapeCsv(trade.getQuantity())).append(",")
					.append(escapeCsv(trade.getStopLoss())).append(",").append(escapeCsv(trade.getTargetPrice()))
					.append(",").append(escapeCsv(trade.getBrokerage())).append(",")
					.append(escapeCsv(trade.getBroker())).append(",").append(escapeCsv(trade.getCurrency())).append(",")
					.append(escapeCsv(trade.getDesc())).append(",").append(escapeCsv(trade.getNetProfitLoss()))
					.append(",").append(escapeCsv(trade.getStatus())).append(",")
					.append(escapeCsv(trade.getCreatedAt())).append("\n");
		}

		log.info("Monthly Trading CSV Generated :: Customer :: {} Records :: {}", customerId, monthlyTradingReport.size());
		return csvData.toString().getBytes(StandardCharsets.UTF_8);
	}

	private String escapeCsv(Object value) {
		if (value == null) {
			return "";
		}
		String data = value.toString();
		return "\"" + data.replace("\"", "\"\"") + "\"";
	}
}
