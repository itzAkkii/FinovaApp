package com.finance.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.finance.entity.FinovaKYCDetails;
import com.finance.entity.FinovaUserDetails;
import com.finance.model.CustomerDetails;
import com.finance.model.FinPasswordDetails;
import com.finance.model.FinovaKYCRequest;

public interface CustomerService {
	
	boolean isKycApproved();
	
	public FinovaUserDetails validateUser(FinovaUserDetails userRegister);

	public FinovaUserDetails userLogin(CustomerDetails customerDetails);

	public FinovaUserDetails addUser(FinovaUserDetails userRegister);
	
	public String userLogOut();
	
    public FinovaUserDetails getFinovaUser();

	public FinovaUserDetails updateProfile(FinovaUserDetails finovaUserDetails);

	public FinPasswordDetails changePassword(FinPasswordDetails finPasswordDetails);

	public FinovaKYCDetails eKycRegistration(MultipartFile file);

	public FinovaKYCDetails eKYCApproval(FinovaKYCRequest finovaKYCDetails);

	public FinovaKYCDetails fetchProfilePicture();

	public List<FinovaKYCDetails> checkerMaker();
}
