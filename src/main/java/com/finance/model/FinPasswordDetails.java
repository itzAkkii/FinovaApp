package com.finance.model;

import lombok.Data;

@Data
public class FinPasswordDetails {

	private String otpRefId;
	private String userId;
	private String oldPassword;
	private String password;
	private String confirmPassword;
	private String status;
}
