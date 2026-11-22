package com.finance.utils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.finance.entity.FinovaUserDetails;
import com.finance.exception.FinovaException;
import com.finance.model.AddMoneyRequest;
import com.finance.model.CustomerDetails;
import com.finance.model.FinTradeRequest;
import com.finance.model.TransactionDetails;

import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class RequestValidator {

	@Autowired
	private HttpSession httpSession;

	public boolean preValidateDetailsforUser(FinovaUserDetails finovaUserDetails) {
		if (finovaUserDetails == null || finovaUserDetails.getMobileNo() == null
				|| finovaUserDetails.getMobileNo().trim().isEmpty()) {
			log.debug("[{}] Mobile Number is required", httpSession.getId());
			return false;
		}
		String mobileNo = finovaUserDetails.getMobileNo().trim();
		if (!mobileNo.matches("^[6-9][0-9]{9}$")) {
			log.debug("[{}] Mobile Number is invalid", httpSession.getId());
			return false;
		}
		log.debug("[{}] Required fields validated successfully", httpSession.getId());
		return true;
	}

	public void validateDetailsforUserRegistration(FinovaUserDetails userRegister) {
		log.debug("[{}] Validating Required Fields for User Registration", httpSession.getId());

		if (userRegister.getFirstName() == null || userRegister.getFirstName().trim().isEmpty()) {
			throw new FinovaException("FIN3002");
		}

		if (userRegister.getLastName() == null || userRegister.getLastName().trim().isEmpty()) {
			throw new FinovaException("FIN3003");
		}

		String email = userRegister.getEmail();
		if (email == null || email.trim().isEmpty()) {
			throw new FinovaException("FIN3004");
		}

		String emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
		if (!email.matches(emailRegex)) {
			throw new FinovaException("FIN3005");
		}

		String mobileNo = userRegister.getMobileNo();
		if (mobileNo == null || mobileNo.trim().isEmpty()) {
			throw new FinovaException("FIN3001");
		}

		if (!mobileNo.matches("^[6-9]\\d{9}$")) {
			throw new FinovaException("FIN3006");
		}

		if (userRegister.getDob() == null || userRegister.getDob().toString().trim().isEmpty()) {
			throw new FinovaException("FIN3008");
		}

		if (userRegister.getMaritalStatus() == null || userRegister.getMaritalStatus().trim().isEmpty()) {
			throw new FinovaException("FIN3009");
		}

		if (userRegister.getUserName() == null || userRegister.getUserName().trim().isEmpty()) {
			throw new FinovaException("FIN3010");
		}

		String password = userRegister.getPassword();
		if (password == null || password.trim().isEmpty()) {
			throw new FinovaException("FIN3011");
		}

		String passwordRegex = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&#^()_+=-])[A-Za-z\\d@$!%*?&#^()_+=-]{8,20}$";
		if (!password.matches(passwordRegex)) {
			throw new FinovaException("FIN3012");
		}
		log.debug("[{}] All Required Fields Validated Successfully for Customer Registration", httpSession.getId());
	}

	public void validateDetailsforExpenseReportByCategory(TransactionDetails expenseRequest) {
		log.debug("[{}] Validing Required Field for Expense Report By category", httpSession.getId());

		if (expenseRequest.getFromDate() == null || expenseRequest.getFromDate().equals("")
				|| expenseRequest.getFromDate().isEmpty()) {
			log.debug("[" + httpSession.getId() + "] ==> From Date is Null");
			throw new FinovaException("FIN0001");
		}

		if (expenseRequest.getToDate() == null || expenseRequest.getToDate().equals("")
				|| expenseRequest.getToDate().isEmpty()) {
			log.debug("[" + httpSession.getId() + "] ==> To Date is Null");
			throw new FinovaException("FIN0001");
		}

		if (expenseRequest.getTransactionTitle() == null || expenseRequest.getTransactionTitle().equals("")
				|| expenseRequest.getTransactionTitle().isEmpty()) {
			log.debug("[" + httpSession.getId() + "] ==> Title is Null");
			throw new FinovaException("FIN0001");
		}
	}

	public void validateDetailsforUserLogin(CustomerDetails customerDetails) {
		log.debug("[{}] Validing Required Field for Customer Login", httpSession.getId());

		if (customerDetails.getUserName() == null || customerDetails.getUserName().equals("")
				|| customerDetails.getUserName().isEmpty()) {
			log.debug("[" + httpSession.getId() + "] ==> User Name is Null");
			throw new FinovaException("FIN3010");
		}

		if (customerDetails.getPassword() == null || customerDetails.getPassword().equals("")
				|| customerDetails.getPassword().isEmpty()) {
			log.debug("[" + httpSession.getId() + "] ==> Password is Null");
			throw new FinovaException("FIN3011");
		}
		log.debug("[{}] All Required Field Validated Successfully for Customer Login", httpSession.getId());
	}

	public void validateDetailsforSaveTrade(FinTradeRequest finTradeRequest) {
		log.debug("[{}] Validating required fields for Save Trade", httpSession.getId());

		if (finTradeRequest.getMarket() == null || finTradeRequest.getMarket().trim().isEmpty()) {
			log.debug("[{}] Market field is empty", httpSession.getId());
			throw new FinovaException("FIN3011");
		}

		if (finTradeRequest.getSymbol() == null || finTradeRequest.getSymbol().trim().isEmpty()) {
			log.debug("[{}] Symbol field is empty", httpSession.getId());
			throw new FinovaException("FIN3102");
		}

		if (finTradeRequest.getProductType() == null || finTradeRequest.getProductType().trim().isEmpty()) {
			log.debug("[{}] Product Type field is empty", httpSession.getId());
			throw new FinovaException("FIN3103");
		}

		if (finTradeRequest.getInstrumentType() == null || finTradeRequest.getInstrumentType().trim().isEmpty()) {
			log.debug("[{}] Instrument Type field is empty", httpSession.getId());
			throw new FinovaException("FIN3104");
		}

		if (finTradeRequest.getDirection() == null || finTradeRequest.getDirection().trim().isEmpty()) {
			log.debug("[{}] Direction field is empty", httpSession.getId());
			throw new FinovaException("FIN3105");
		}

		if (finTradeRequest.getEntryDate() != null && finTradeRequest.getEntryDate().trim().isEmpty()) {
			log.debug("[{}] Entry Date is invalid", httpSession.getId());
			throw new FinovaException("FIN3106");
		}

		if (finTradeRequest.getEntryPrice() == null
				|| finTradeRequest.getEntryPrice().compareTo(java.math.BigDecimal.ZERO) <= 0) {
			log.debug("[{}] Entry Price is invalid", httpSession.getId());
			throw new FinovaException("FIN3107");
		}

		if (finTradeRequest.getExitPrice() == null
				|| finTradeRequest.getExitPrice().compareTo(java.math.BigDecimal.ZERO) <= 0) {
			log.debug("[{}] Exit Price is invalid", httpSession.getId());
			throw new FinovaException("FIN3108");
		}

		if (finTradeRequest.getQuantity() == null
				|| finTradeRequest.getQuantity().compareTo(java.math.BigDecimal.ZERO) <= 0) {
			log.debug("[{}] Quantity is invalid", httpSession.getId());
			throw new FinovaException("FIN3109");
		}

		if (finTradeRequest.getNetProfitLoss() == null || finTradeRequest.getNetProfitLoss().trim().isEmpty()) {
			log.debug("[{}] NetProfitLoss field is empty", httpSession.getId());
			throw new FinovaException("FIN3110");
		}

		if (finTradeRequest.getBrokerage() != null && finTradeRequest.getBrokerage().trim().isEmpty()) {
			log.debug("[{}] Brokerage is invalid", httpSession.getId());
			throw new FinovaException("FIN3111");
		}
		log.debug("[{}] All required fields validated successfully for Save Trade", httpSession.getId());
	}

	public void validateDetailsforAddMoney(AddMoneyRequest addMoneyRequest) {
		log.debug("[{}] Validating required fields for Trading Funds", httpSession.getId());

		if (addMoneyRequest.getTxnType() != null && addMoneyRequest.getTxnType().trim().isEmpty()) {
			log.debug("[{}] TXN Type is invalid", httpSession.getId());
			throw new FinovaException("FIN3201");
		}

		if (addMoneyRequest.getAmount() != null && addMoneyRequest.getAmount().trim().isEmpty()) {
			log.debug("[{}] Amount is invalid", httpSession.getId());
			throw new FinovaException("FIN3202");
		}
		log.debug("[{}] All required fields validated successfully for Trading Funds", httpSession.getId());
	}

}
