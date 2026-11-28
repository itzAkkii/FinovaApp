package com.finance.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.dao.DataAccessException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.finance.entity.FinovaKYCDetails;
import com.finance.entity.FinovaUserDetails;
import com.finance.exception.FinovaException;
import com.finance.model.CustomerDetails;
import com.finance.model.FinMailRequest;
import com.finance.model.FinPasswordDetails;
import com.finance.model.FinovaKYCRequest;
import com.finance.model.FinovaSessionUser;
import com.finance.repository.FinKYCRepository;
import com.finance.repository.UserRegisterRepository;
import com.finance.utils.FinUtils;
import com.finance.utils.FinovaUtil;
import com.finance.utils.RequestValidator;

import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class CustomerServiceImpl implements CustomerService {

	@Value("${finova.profile.upload-dir}")
	private String uploadDirectory;

	private final PasswordEncoder passwordEncoder;
	private final UserRegisterRepository userRegisterRepository;
	private final HttpSession httpSession;
	private final RequestValidator requestValidator;
	private final FinUtils finUtils;
	private final FinovaSessionManager finovaSessionManager;
	private final FinMailService finMailService;
	private final FinKYCRepository finKYCRepository;

	public CustomerServiceImpl(HttpSession httpSession, RequestValidator requestValidator,
			UserRegisterRepository userRegisterRepository, PasswordEncoder passwordEncoder, FinUtils finUtils,
			FinovaSessionManager finovaSessionManager, FinMailService finMailService,
			FinKYCRepository finKYCRepository) {
		this.httpSession = httpSession;
		this.requestValidator = requestValidator;
		this.userRegisterRepository = userRegisterRepository;
		this.passwordEncoder = passwordEncoder;
		this.finUtils = finUtils;
		this.finovaSessionManager = finovaSessionManager;
		this.finMailService = finMailService;
		this.finKYCRepository = finKYCRepository;
	}

	public FinovaUserDetails getFinovaUser() {
		log.trace("[{}] ==> User information service", httpSession.getId());
		FinovaUserDetails finovaUserDetails = null;

		FinovaSessionUser finovaSessionUser = finovaSessionManager.getFinovaUser(httpSession.getId());
		if (finovaSessionUser == null) {
			log.trace("[{}] ==> Login session not found for user information! Login again", httpSession.getId());
			throw new FinovaException("FIN2002");
		}
		log.trace("[{}] ==> Finding User information from Database : {}", httpSession.getId(),
				finovaSessionUser.getUserId());

		finovaUserDetails = this.userRegisterRepository.findById(finovaSessionUser.getUserId()).orElseThrow(() -> {
			log.trace("[{}] ==> Unable to get User information", httpSession.getId());
			throw new FinovaException("FIN1004");
		});

		log.trace("[{}] ==> User information fetched successfully", httpSession.getId());
		return finovaUserDetails;
	}

	@SuppressWarnings("unchecked")
	@Override
	public FinovaUserDetails validateUser(FinovaUserDetails finovaUserDetails) {
		log.trace("[{}] ==> Mobile Validation Service", httpSession.getId());

		if (!requestValidator.preValidateDetailsforUser(finovaUserDetails)) {
			log.info("[{}] ==> Validation failed", httpSession.getId());
			throw new FinovaException("FIN3001");
		}

		FinovaUserDetails registeredUser = null;
		try {
			registeredUser = (FinovaUserDetails) userRegisterRepository
					.findByMobileNo(finovaUserDetails.getMobileNo().trim()).orElseThrow(() -> {
						log.warn("[{}] ==> Invalid login credentials", httpSession.getId());
						throw new FinovaException("FIN3007");
					});
		} catch (Throwable e) {
			log.trace("[{}] ==> Exception Occured...", httpSession.getId());
			e.printStackTrace();
		}
		return registeredUser;
	}

	@Override
	public FinovaUserDetails addUser(FinovaUserDetails userRegister) {
		log.trace("[{}] ==> User Registration service", httpSession.getId());

		this.requestValidator.validateDetailsforUserRegistration(userRegister);

		String userId = "FIN" + this.finUtils.generateRandomString(5);
		userRegister.setUserId(userId);

		String rawPassword = userRegister.getPassword();
		String encryptedPassword = passwordEncoder.encode(rawPassword);
		userRegister.setPassword(encryptedPassword);

		FinovaUserDetails userRegistered = Optional.of(this.userRegisterRepository.save(userRegister))
				.orElseThrow(() -> {
					log.error("[{}] ==> Failed to save User Details to Database", httpSession.getId());
					return new FinovaException("FIN1002");
				});

		FinMailRequest userRegistrationMail = new FinMailRequest();
		userRegistrationMail.setTo(userRegister.getEmail());
		userRegistrationMail.setSubject("Welcome to FINOVA – Registration Successful!");
		userRegistrationMail.setMessage("Dear " + userRegister.getUserName() + ",\n\n" + "Welcome to FINOVA!\n\n"
				+ "We are delighted to have you onboard. Your registration has been completed successfully.\n\n"
				+ "With FINOVA, you can manage your personal finances, track your income and expenses, "
				+ "monitor your investments, and stay on top of your financial goals — all in one place.\n\n"
				+ "Best Regards,\n" + "🌿 FINOVA Team\n" + "Smart Finance. Smarter Future.\n\n"
				+ "This is an automated email. Please do not reply to this message.");

		finMailService.sendMail(userRegistrationMail);

		log.debug("[{}] ==> User Registration Successful", httpSession.getId());
		return userRegistered;
	}

	@Override
	public FinovaUserDetails userLogin(CustomerDetails customerDetails) {
		log.debug("[{}] ==> User Login Service :: {}", httpSession.getId(), customerDetails);
		FinovaSessionUser finovaSessionUser = null;

		this.requestValidator.validateDetailsforUserLogin(customerDetails);

		String userName = customerDetails.getUserName();
		log.debug("[{}] ==> Checking User in DB", httpSession.getId());
		FinovaUserDetails finovaUser = userRegisterRepository.findByUserName(userName).orElseThrow(() -> {
			log.warn("[{}] ==> User Not Found", httpSession.getId());
			return new FinovaException("FIN1004");
		});

		String enteredPassword = customerDetails.getPassword();
		String storedPassword = finovaUser.getPassword();
		if (!passwordEncoder.matches(enteredPassword, storedPassword)) {
			log.warn("[{}] ==> Invalid login credentials", httpSession.getId());
			throw new FinovaException("FIN1008");
		}
		log.debug("[{}] ==> Password verified successfully", httpSession.getId());

		try {
			log.debug("[{}] ==> Checking User Session in REDIS", httpSession.getId());
			finovaSessionUser = finovaSessionManager.getFinovaUser(httpSession.getId());
		} catch (Exception e) {
			log.error("[{}] ==> Unable to retrieve session from REDIS", httpSession.getId(), e);
			throw new FinovaException("FIN2004");
		}

		if (finovaSessionUser == null) {
			log.debug("[{}] ==> Session not available in REDIS", httpSession.getId());
			finovaSessionUser = new FinovaSessionUser(finovaUser.getUserId(), customerDetails.getLastLogin());
			String status = null;
			try {
				status = finovaSessionManager.addFinovaUser(finovaSessionUser);
			} catch (Exception e) {
				log.error("[{}] ==> Unable to create REDIS session", httpSession.getId(), e);
				throw new FinovaException("FIN1007");
			}

			if ("FAIL".equalsIgnoreCase(status) || status == null) {
				log.error("[{}] ==> REDIS session creation failed", httpSession.getId());
				throw new FinovaException("FIN1007");
			}
			log.info("[{}] ==> User session created successfully in REDIS", httpSession.getId());
		} else {
			log.debug("[{}] ==> Existing REDIS session found", httpSession.getId());
		}

		log.info("[{}] ==> User Login Successful :: USER_ID: {}", httpSession.getId(), finovaUser.getUserId());
		return finovaUser;
	}

	@Override
	public String userLogOut() {
		String sessionId = httpSession.getId();
		log.debug("[{}] ==> User LogOut Service ::", sessionId);
		FinovaSessionUser finovaSessionUser = null;
		try {
			finovaSessionUser = finovaSessionManager.getFinovaUser(sessionId);
		} catch (Exception e) {
			log.error("[{}] ==> Unable to get session information from REDIS", sessionId, e);
			throw new FinovaException("FIN1007");
		}
		if (finovaSessionUser != null) {
			log.debug("[{}] ==> Deleting user information from REDIS", sessionId);
			try {
				finovaSessionManager.deleteFinovaUser(sessionId);
				log.debug("[{}] ==> User Logout details updated successfully", sessionId);
			} catch (Exception e) {
				log.error("[{}] ==> Unable to delete user session information from REDIS", sessionId, e);
				throw new FinovaException("FIN1007");
			}

			log.debug("[{}] ==> User removed from Redis successfully", sessionId);
			return "SUCCESS";
		} else {
			log.debug("[{}] ==> User already logged out/not found", sessionId);
			throw new FinovaException("FIN2006");
		}
	}

	@Override
	public FinovaUserDetails updateProfile(FinovaUserDetails finovaUserProfile) {
		log.debug("[{}] ==> User Profile Update Service :: {}", httpSession.getId(), finovaUserProfile);

		FinovaUserDetails finovaUserDetails = null;
		FinovaUserDetails userProfileUpdated = null;
		finovaUserDetails = this.getFinovaUser();
		if (finovaUserDetails == null) {
			log.debug("[] ==> User Not Found");
			throw new FinovaException("FIN1004");
		} else {
			log.trace("[" + this.httpSession.getId() + "] ==> User information fetched successfully");

			Optional.ofNullable(finovaUserProfile.getAddress()).ifPresent(finovaUserDetails::setAddress);
			Optional.ofNullable(finovaUserProfile.getEmail()).ifPresent(finovaUserDetails::setEmail);
			Optional.ofNullable(finovaUserProfile.getMaritalStatus()).ifPresent(finovaUserDetails::setMaritalStatus);
			Optional.ofNullable(finovaUserProfile.getMobileNo()).ifPresent(finovaUserDetails::setMobileNo);
			Optional.ofNullable(finovaUserProfile.getUserName()).ifPresent(finovaUserDetails::setUserName);

			userProfileUpdated = Optional.of(this.userRegisterRepository.save(finovaUserDetails)).orElseThrow(() -> {
				log.error("[{}] ==> Failed to save User Details to Database", httpSession.getId());
				throw new FinovaException("FIN1007");
			});
		}
		log.debug("[{}] ==> User Profile updated Successfully", userProfileUpdated);
		return userProfileUpdated;
	}

	@Override
	public FinPasswordDetails changePassword(FinPasswordDetails finPasswordDetails) {
		log.debug("[{}] ==> Change Password Service", httpSession.getId());

		if (finPasswordDetails.getOldPassword() == null || finPasswordDetails.getOldPassword().trim().isEmpty()) {
			log.trace("[{}] ==> Current Password is Empty", httpSession.getId());
			throw new FinovaException("FIN1009");
		}

		String password = finPasswordDetails.getPassword();
		if (password == null || password.trim().isEmpty()) {
			log.trace("[{}] ==> New Password is Empty", httpSession.getId());
			throw new FinovaException("FIN1010");
		}

		String confirmPassword = finPasswordDetails.getConfirmPassword();
		if (confirmPassword == null || confirmPassword.trim().isEmpty()) {
			log.trace("[{}] ==>  Confirm Password is Empty", httpSession.getId());
			throw new FinovaException("FIN1011");
		}

		if (password.equals(finPasswordDetails.getOldPassword())) {
			log.trace("[{}] ==> Old Password and New Password is same", httpSession.getId());
			throw new FinovaException("FIN1013");
		}

		if (!password.equals(confirmPassword)) {
			log.trace("[{}] ==> New Password and Confirm Password do not match", httpSession.getId());
			throw new FinovaException("FIN1012");
		}

		FinovaUserDetails finovaUser = this.getFinovaUser();
		if (finovaUser == null) {
			log.trace("[{}] ==> Unable to get customer information", httpSession.getId());
			throw new FinovaException("FIN2001");
		}

		if (!passwordEncoder.matches(finPasswordDetails.getOldPassword(), finovaUser.getPassword())) {
			log.trace("[{}] ==> Wrong Current Password", httpSession.getId());
			throw new FinovaException("FIN1014");
		}

		String encryptedPassword = passwordEncoder.encode(password);
		finovaUser.setPassword(encryptedPassword);

		finovaUser = userRegisterRepository.save(finovaUser);
		if (finovaUser == null) {
			log.error("[{}] ==> Unable to update user details", httpSession.getId());
			throw new FinovaException("FIN1007");
		}

		log.info("[{}] ==> Password Updated Successfully", httpSession.getId());
		finPasswordDetails.setStatus("S");
		return finPasswordDetails;
	}

	@Override
	public boolean isKycApproved() {
		FinovaUserDetails user = this.getFinovaUser();
		if (user == null) {
			return false;
		}
		FinovaKYCDetails kyc = finKYCRepository.findTopByUserIdOrderByCreatedAtDesc(user.getUserId());
		return kyc != null && FinovaUtil.KYC_APPROVED.equalsIgnoreCase(kyc.getKycStatus());
	}

	@Override
	public FinovaKYCDetails eKycRegistration(MultipartFile file) {
		log.debug("[{}] ==> Upload E-KYC Service", httpSession.getId());

		FinovaUserDetails finovaUserDetails = this.getFinovaUser();
		if (finovaUserDetails == null) {
			log.debug("[{}] ==> User Not Found", httpSession.getId());
			throw new FinovaException("FIN1004");
		}

		if (file == null || file.isEmpty()) {
			log.debug("[{}] ==> Empty Provide Picture", httpSession.getId());
			throw new FinovaException("FIN1019");
		}

		String contentType = file.getContentType();
		if (contentType == null || !List.of("image/jpeg", "image/png", "image/webp").contains(contentType)) {
			log.debug("[{}] ==> File Format Wrong", httpSession.getId());
			throw new FinovaException("FIN1018");
		}

		FinovaKYCDetails finovaKYCDetails = finKYCRepository
				.findTopByUserIdOrderByCreatedAtDesc(finovaUserDetails.getUserId());

		if (finovaKYCDetails == null) {
			finovaKYCDetails = new FinovaKYCDetails();

			String kycId = "FIN" + this.finUtils.dateFormat() + this.finUtils.generateRandomString(4);

			finovaKYCDetails.setKycId(kycId);
			finovaKYCDetails.setUserId(finovaUserDetails.getUserId());
			finovaKYCDetails.setCreatedAt(this.finUtils.getDate());

			log.debug("[{}] ==> Creating New KYC Details", httpSession.getId());

		} else {
			log.debug("[{}] ==> Existing KYC Details Found. Updating Record", httpSession.getId());
		}

		try {
			Path directory = Paths.get(uploadDirectory);
			String extension = switch (contentType) {
			case "image/jpeg" -> ".jpg";
			case "image/png" -> ".png";
			case "image/webp" -> ".webp";
			default -> throw new FinovaException("FIN1017");
			};

			String fileName = "FIN_KYC_" + this.finUtils.generateRandomString(10) + extension;

			Path filePath = directory.resolve(fileName);
			Files.createDirectories(directory);
			log.debug("[{}] ==> User KYC Details Uploading...", httpSession.getId());
			Files.copy(file.getInputStream(), filePath);

			finovaKYCDetails.setUserName(finovaUserDetails.getUserName());
			finovaKYCDetails.setFullName(finovaUserDetails.getFirstName() + " " + finovaUserDetails.getLastName());
			finovaKYCDetails.setDateOfBirth(finovaUserDetails.getDob());
			finovaKYCDetails.setGender(finovaUserDetails.getGender());
			finovaKYCDetails.setAddress(finovaUserDetails.getAddress());
			finovaKYCDetails.setCity("Pune");
			finovaKYCDetails.setState("MAHARASTRA");
			finovaKYCDetails.setCountry("INDIA");

			finovaKYCDetails.setProfilePicture(fileName);
			finovaKYCDetails.setFilePath(filePath.toString());
			finovaKYCDetails.setKycStatus("P");

			log.debug("[{}] ==> Saving KYC details into DB {}", httpSession.getId(), finovaKYCDetails);
			return finKYCRepository.save(finovaKYCDetails);
		} catch (IOException | DataAccessException e) {
			log.error("[{}] ==> Unable to upload Profile Picture", httpSession.getId(), e);
			throw new FinovaException("FIN1016");
		}
	}

	@Override
	public FinovaKYCDetails fetchProfilePicture() {
		log.debug("[{}] ==> Fetch Profile Picture Service", httpSession.getId());

		FinovaUserDetails finovaUserDetails = this.getFinovaUser();
		if (finovaUserDetails == null) {
			log.debug("[{}] ==> User Not Found", httpSession.getId());
			throw new FinovaException("FIN1004");
		}

		FinovaKYCDetails kycDetails = finKYCRepository
				.findTopByUserIdOrderByCreatedAtDesc(finovaUserDetails.getUserId());
		if (kycDetails == null) {
			throw new FinovaException("FIN1015");
		}

		try {

			String fileName = kycDetails.getProfilePicture();
			if (fileName == null || fileName.isBlank()) {
				throw new FinovaException("FIN1015");
			}

			Path directory = Paths.get(uploadDirectory).toAbsolutePath().normalize();
			Path filePath = directory.resolve(fileName).normalize();
			if (!filePath.startsWith(directory)) {
				throw new FinovaException("FIN1017");
			}

			if (!Files.exists(filePath) || !Files.isRegularFile(filePath) || !Files.isReadable(filePath)) {
				log.error("[{}] ==> Profile Picture File Not Found", httpSession.getId());
				throw new FinovaException("FIN1015");
			}

			byte[] imageBytes = Files.readAllBytes(filePath);
			String base64Image = Base64.getEncoder().encodeToString(imageBytes);
			kycDetails.setProfilePicture(base64Image);

			log.debug("[{}] ==> Profile Picture Retrieved Successfully", httpSession.getId());
			return kycDetails;
		} catch (IOException e) {
			log.error("[{}] ==> Unable to Fetch Profile Picture", httpSession.getId(), e);
			throw new FinovaException("FIN1015");
		}
	}

	@Override
	public FinovaKYCDetails eKYCApproval(FinovaKYCRequest finovaKYCRequest) {
		log.debug("[{}] ==> Approve E-KYC Service", httpSession.getId());
		String kycStatus = finovaKYCRequest.getKycStatus();
		String kycId = finovaKYCRequest.getKycId();

		FinovaUserDetails finovaUserDetails = this.getFinovaUser();
		if (finovaUserDetails == null) {
			log.debug("[{}] ==> User Not Found", httpSession.getId());
			throw new FinovaException("FIN1004");
		}

		FinovaKYCDetails finovaKYCDetails = finKYCRepository.findById(kycId).orElseThrow(() -> {
			log.debug("[{}] ==> Pending KYC Details Not Found", httpSession.getId());
			return new FinovaException("FIN1021");
		});

		Optional.ofNullable(kycStatus).filter(status -> !status.isBlank()).ifPresent(finovaKYCDetails::setKycStatus);
		Optional.ofNullable(finovaKYCRequest.getRejectionReason()).filter(reason -> !reason.isBlank())
				.ifPresent(finovaKYCDetails::setRejectionReason);
		finovaKYCDetails.setVerifiedBy("KIRAN");
		finovaKYCDetails.setVerifiedAt(this.finUtils.getDate());
		finovaKYCDetails.setUpdatedAt(this.finUtils.getDate());

		finovaKYCDetails = finKYCRepository.save(finovaKYCDetails);
		if (finovaKYCDetails == null) {
			log.debug("[{}] ==> Unable to Update E-KYC Details", httpSession.getId());
			throw new FinovaException("FIN1020");
		}

		log.debug("[{}] ==> KYC Status Updated Successfully", httpSession.getId());
		return finovaKYCDetails;
	}

	@Override
	public List<FinovaKYCDetails> checkerMaker() {
		log.debug("[{}] ==> Checker/Mekar Service", httpSession.getId());

		FinovaUserDetails finovaUserDetails = this.getFinovaUser();
		if (finovaUserDetails == null) {
			log.debug("[{}] ==> User Not Found", httpSession.getId());
			throw new FinovaException("FIN1004");
		}

		List<FinovaKYCDetails> finovaKYCDetailsList = finKYCRepository.findPendingKYC();
		if (finovaKYCDetailsList.isEmpty()) {
			log.debug("[{}] ==> Pending KYC Details Not Found", httpSession.getId());
			throw new FinovaException("FIN1021");
		}

		log.debug("[{}] ==> E-KYC data {} ", httpSession.getId(), finovaKYCDetailsList);
		return finovaKYCDetailsList;
	}

}
