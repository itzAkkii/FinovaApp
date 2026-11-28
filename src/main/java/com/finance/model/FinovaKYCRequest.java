package com.finance.model;

import lombok.Data;

@Data
public class FinovaKYCRequest {

    private String kycId;
    private String kycStatus;
    private String rejectionReason;
}
