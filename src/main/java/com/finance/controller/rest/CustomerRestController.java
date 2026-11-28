package com.finance.controller.rest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.finance.controller.RestApiController;
import com.finance.entity.FinovaKYCDetails;
import com.finance.entity.FinovaUserDetails;
import com.finance.exception.FinovaException;
import com.finance.model.CustomerDetails;
import com.finance.model.FinPasswordDetails;
import com.finance.model.FinovaKYCRequest;
import com.finance.service.CustomerService;
import com.finance.service.TransactionService;
import com.finance.utils.FinovaUtil;

import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Controller
@RequestMapping("/customer")
public class CustomerRestController {

	private static final ZoneId APP_ZONE = ZoneId.of("Asia/Kolkata");

	private final HttpSession httpSession;
	private final CustomerService customerService;
	private final TransactionService transactionService;

	public CustomerRestController(HttpSession httpSession, CustomerService customerService,
			TransactionService transactionService) {
		this.httpSession = httpSession;
		this.customerService = customerService;
		this.transactionService = transactionService;
	}

	@GetMapping("/session-expired")
	public String sessionExpired() {
		return "session-expired";
	}

	@PostMapping("/validation")
	public ResponseEntity<Map<String, Object>> validateUserName(@RequestBody FinovaUserDetails finovaUserDetails) {
		log.debug("[{}] ==> Service Called :: Mobile Validation", httpSession.getId());

		FinovaUserDetails uservalidated = this.customerService.validateUser(finovaUserDetails);
		Map<String, Object> responseData = new HashMap<>();
		if (uservalidated != null) {
			responseData.put("RESP_STATUS", FinovaUtil.SUCCESS_RESP_MESSAGE);
			responseData.put("RESP_CODE", FinovaUtil.SUCCESS_RESP_CODE);
			responseData.put("INFORMATION", "User Validated successfully");
			responseData.put("DATA", uservalidated);
		} else {
			responseData.put("RESP_STATUS", FinovaUtil.FAILED_RESP_MESSAGE);
			responseData.put("RESP_CODE", "FIN1004");
			responseData.put("INFORMATION", "User Not Found");
		}

		log.info("[{}] ==> Final Response: {}", httpSession.getId(), responseData);
		return ResponseEntity.status(HttpStatus.OK).headers(RestApiController.getHeaders()).body(responseData);
	}

	@GetMapping("/register")
	public String registerPage() {
		return "register";
	}

	@PostMapping("/register")
	public ResponseEntity<Map<String, Object>> userRegistration(@RequestBody FinovaUserDetails finovaUserDetails) {
		log.debug("[{}] ==> Service Called :: User Registration", httpSession.getId());

		FinovaUserDetails registeredUser = this.customerService.addUser(finovaUserDetails);

		Map<String, Object> responseData = new HashMap<>();
		responseData.put("RESP_STATUS", FinovaUtil.SUCCESS_RESP_MESSAGE);
		responseData.put("RESP_CODE", FinovaUtil.SUCCESS_RESP_CODE);
		responseData.put("INFORMATION", "User Registered successfully");
		responseData.put("USER_ID", registeredUser.getUserId());
		responseData.put("DATA", registeredUser);

		log.info("[{}] ==> Final Response: {}", httpSession.getId(), responseData);
		return ResponseEntity.status(HttpStatus.OK).headers(RestApiController.getHeaders()).body(responseData);
	}

	@GetMapping("/login")
	public String loginPage(Model model) {
		model.addAttribute("customerDetails", new CustomerDetails());
		return "login";
	}

	@PostMapping("/login")
	public ResponseEntity<Map<String, Object>> customerLogin(@RequestBody CustomerDetails customerDetails) {
		log.debug("[{}] ==> Service Called :: Customer Login", httpSession.getId());

		FinovaUserDetails finovaUser = this.customerService.userLogin(customerDetails);

		Map<String, Object> responseData = new HashMap<>();
		responseData.put("RESP_STATUS", FinovaUtil.SUCCESS_RESP_MESSAGE);
		responseData.put("RESP_CODE", FinovaUtil.SUCCESS_RESP_CODE);
		responseData.put("INFORMATION", "User Log-in successfully");
		responseData.put("USER_ID", finovaUser.getUserId());
		responseData.put("DATA", finovaUser);

		log.info("[{}] ==> Final Response: {}", httpSession.getId(), responseData);
		return ResponseEntity.status(HttpStatus.OK).headers(RestApiController.getHeaders()).body(responseData);
	}

	@GetMapping("/logout")
	public String userLogOut(HttpSession session, RedirectAttributes redirectAttributes) {
		String sessionId = session.getId();
		log.info("[{}] ==> Service Called :: User Logout", sessionId);
		try {
			customerService.userLogOut();
			log.info("[{}] ==> User Logged Out Successfully", sessionId);

			redirectAttributes.addFlashAttribute("successMessage", "User logged out successfully");
		} catch (FinovaException e) {
			log.error("[{}] ==> Logout Exception: {}", sessionId, e.getMessage());
			redirectAttributes.addFlashAttribute("errorMessage", "User already logged out/not found");
		} finally {
			try {
				session.invalidate();
			} catch (IllegalStateException e) {
				log.info("[{}] ==> HTTP session already invalidated", sessionId);
			}
		}
		return "redirect:/customer/login";
	}

	@GetMapping("/home")
	public String home(Model model) {
		log.info("[{}] ==> Fetching monthly totals", httpSession.getId());

		LocalDate today = LocalDate.now(APP_ZONE);
		int year = today.getYear();
		int month = today.getMonthValue();

		try {
			// Resets to 0 on the 1st of every month, then counts up as transactions are
			BigDecimal totalIncome = transactionService.getTotalIncome(year, month);
			BigDecimal totalExpense = transactionService.getTotalExpense(year, month);

			// All months combined, so it carries forward
			BigDecimal balance = transactionService.getOverallBalance();

			model.addAttribute("totalIncome", totalIncome);
			model.addAttribute("totalExpense", totalExpense);
			model.addAttribute("balance", balance);
			model.addAttribute("kycApproved", customerService.isKycApproved());
			
			return "home";
		} catch (FinovaException e) {
			log.error("[{}] ==> {}. Redirecting to login.", httpSession.getId(), e.getMessage());
			model.addAttribute("kycApproved", customerService.isKycApproved());
			return "redirect:/customer/session-expired";

		} catch (Exception e) {
			log.error("[{}] ==> Unable to load dashboard totals", httpSession.getId(), e);
			model.addAttribute("totalIncome", BigDecimal.ZERO);
			model.addAttribute("totalExpense", BigDecimal.ZERO);
			model.addAttribute("balance", BigDecimal.ZERO);
			model.addAttribute("kycApproved", customerService.isKycApproved());
			
			return "redirect:/customer/session-expired";
		}
	}

	@PostMapping("/info")
	public ResponseEntity<Map<String, Object>> userInfo() {
		log.info("[{}] ==> Service Called :: Customer Information [{}]", httpSession.getId(), httpSession.getId());

		FinovaUserDetails userProfile = this.customerService.getFinovaUser();
		log.info("[{}] ==> Profile Information Fetched Successfully", httpSession.getId());

		Map<String, Object> responseData = new HashMap<>();
		responseData.put("RESP_STATUS", FinovaUtil.SUCCESS_RESP_MESSAGE);
		responseData.put("RESP_CODE", FinovaUtil.SUCCESS_RESP_CODE);
		responseData.put("userId", userProfile.getUserId());
		responseData.put("userName", userProfile.getUserName());
		responseData.put("dob", userProfile.getDob());
		responseData.put("gender", userProfile.getGender());
		responseData.put("maritalStatus", userProfile.getMaritalStatus());
		responseData.put("mobile", userProfile.getMobileNo());
		responseData.put("email", userProfile.getEmail());
		responseData.put("address", userProfile.getAddress());

		log.info("[{}] ==> Final Response: {}", httpSession.getId(), responseData);
		return ResponseEntity.ok().headers(RestApiController.getHeaders()).body(responseData);
	}

	@PostMapping("/update/profile")
	public ResponseEntity<?> updateProfileData(@RequestBody FinovaUserDetails FinovaUserDetails) {
		log.trace("[" + httpSession.getId() + "] ==> Service Called :: Update Profile Information ["
				+ httpSession.getId() + "]");
		FinovaUserDetails userProfile = null;

		userProfile = customerService.updateProfile(FinovaUserDetails);

		Map<String, Object> responseData = new HashMap<>();
		responseData.put("RESP_STATUS", FinovaUtil.SUCCESS_RESP_MESSAGE);
		responseData.put("RESP_CODE", FinovaUtil.SUCCESS_RESP_CODE);
		responseData.put("INFORMATION", "User Log-in successfully");
		responseData.put("USER_ID", userProfile.getUserId());
		responseData.put("DATA", userProfile);

		log.info("[{}] ==> Final Response: {}", httpSession.getId(), responseData);
		return ResponseEntity.status(HttpStatus.OK).headers(RestApiController.getHeaders()).body(responseData);
	}

	@PostMapping("/change/password")
	public ResponseEntity<?> changeUserPassword(@RequestBody FinPasswordDetails finPasswordDetails) {
		log.trace("[" + httpSession.getId() + "] ==> Service Called :: Change User Password [" + httpSession.getId()
				+ "]");

		FinPasswordDetails userPasswordChanged = customerService.changePassword(finPasswordDetails);

		Map<String, Object> responseData = new HashMap<>();
		responseData.put("RESP_STATUS", FinovaUtil.SUCCESS_RESP_MESSAGE);
		responseData.put("RESP_CODE", FinovaUtil.SUCCESS_RESP_CODE);
		responseData.put("INFORMATION", "User Log-in successfully");
		responseData.put("DATA", userPasswordChanged);

		log.info("[{}] ==> Final Response: {}", httpSession.getId(), responseData);
		return ResponseEntity.status(HttpStatus.OK).headers(RestApiController.getHeaders()).body(responseData);
	}

	@PostMapping(value = "/e-kyc/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<?> userEKYCUpload(@RequestParam("file") MultipartFile file) {
		log.trace("[{}] ==> Service Called :: E-KYC Registration", httpSession.getId());

		FinovaKYCDetails ekycUploaded = this.customerService.eKycRegistration(file);

		Map<String, Object> responseData = new HashMap<>();
		responseData.put("RESP_STATUS", FinovaUtil.SUCCESS_RESP_MESSAGE);
		responseData.put("RESP_CODE", FinovaUtil.SUCCESS_RESP_CODE);
		responseData.put("INFORMATION", "E-KYC Done Successfully");
		responseData.put("DATA", ekycUploaded);

		log.info("[{}] ==> E-KYC Registration Successful", httpSession.getId());
		return ResponseEntity.status(HttpStatus.OK).headers(RestApiController.getHeaders()).body(responseData);
	}

	@GetMapping("/profile-picture")
	public ResponseEntity<Map<String, Object>> fetchProfilePicture() {
		log.trace("[{}] ==> Service Called :: Fetch Profile Picture", httpSession.getId());

		FinovaKYCDetails kycDetails = customerService.fetchProfilePicture();

		Map<String, Object> responseData = new HashMap<>();
		responseData.put("RESP_STATUS", FinovaUtil.SUCCESS_RESP_MESSAGE);
		responseData.put("RESP_CODE", FinovaUtil.SUCCESS_RESP_CODE);
		responseData.put("INFORMATION", "Profile Picture Fetched Successfully");
		responseData.put("DATA", kycDetails);

		log.info("[{}] ==> Profile Picture Fetched Successfully", httpSession.getId());
		return ResponseEntity.status(HttpStatus.OK).headers(RestApiController.getHeaders()).body(responseData);
	}

	@PostMapping(value = "/e-kyc/approve")
	public ResponseEntity<?> eKYCApprove(@RequestBody FinovaKYCRequest finovaKYCDetails) {
		log.trace("[{}] ==> Service Called :: E-KYC Approval", httpSession.getId());

		FinovaKYCDetails eKYCApproved = this.customerService.eKYCApproval(finovaKYCDetails);

		Map<String, Object> responseData = new HashMap<>();
		responseData.put("RESP_STATUS", FinovaUtil.SUCCESS_RESP_MESSAGE);
		responseData.put("RESP_CODE", FinovaUtil.SUCCESS_RESP_CODE);
		responseData.put("INFORMATION", "E-KYC Apprroved");
		responseData.put("DATA", eKYCApproved);

		log.info("[{}] ==> E-KYC Approval Success", httpSession.getId());
		return ResponseEntity.status(HttpStatus.OK).headers(RestApiController.getHeaders()).body(responseData);
	}
	
	@GetMapping("/checker-maker")
	public String checkerMakerPage() {
	    return "checker-maker"; 
	}
	
	@GetMapping("/checker/maker")
	public ResponseEntity<Map<String, Object>> checkerMaker() {
		log.trace("[{}] ==> Service Called :: Checker Maker Approval", httpSession.getId());

		List<FinovaKYCDetails> kycDetails = customerService.checkerMaker();

		Map<String, Object> responseData = new HashMap<>();
		responseData.put("RESP_STATUS", FinovaUtil.SUCCESS_RESP_MESSAGE);
		responseData.put("RESP_CODE", FinovaUtil.SUCCESS_RESP_CODE);
		responseData.put("INFORMATION", "User KYC data fetched Successfully");
		responseData.put("DATA", kycDetails);

		log.info("[{}] ==> User E-KYC Data Fetched Successfully", httpSession.getId());
		return ResponseEntity.status(HttpStatus.OK).headers(RestApiController.getHeaders()).body(responseData);
	}

}
