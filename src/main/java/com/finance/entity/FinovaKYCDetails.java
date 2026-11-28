package com.finance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

@Data
@Entity
@Table(name = "FIN_KYC_DETAILS")
public class FinovaKYCDetails {

    @Id
    @Column(name = "KYC_ID")
    private String kycId;

    @Column(name = "USER_ID")
    private String userId;

    @Column(name = "FULL_NAME")
    private String fullName;

    @Column(name = "DATE_OF_BIRTH")
    private String dateOfBirth;

    @Column(name = "GENDER")
    private String gender;

    @Column(name = "PAN_NUMBER")
    private String panNumber;

    @Column(name = "AADHAAR_NUMBER")
    private String aadhaarNumber;

    @Column(name = "ADDRESS", length = 500) 
    private String address;

    @Column(name = "CITY")
    private String city;

    @Column(name = "STATE")
    private String state;

    @Column(name = "COUNTRY")
    private String country;

    @Column(name = "PIN_CODE")
    private String pinCode;

    @Column(name = "IDENTITY_PROOF_TYPE")
    private String identityProofType;

    @Column(name = "ADDRESS_PROOF_TYPE")
    private String addressProofType;

    @Column(name = "ADDRESS_PROOF_DOCUMENT")
    private String addressProofDocument;

    @Column(name = "PROFILE_PICTURE")
    private String profilePicture;
    
    @Column(name = "FILE_PATH")
    private String filePath;

    @Column(name = "KYC_STATUS")
    private String kycStatus;

    @Column(name = "REJECTION_REASON", length = 500)
    private String rejectionReason;

    @Column(name = "VERIFIED_BY")
    private String verifiedBy;

    @Column(name = "VERIFIED_AT")
    private String verifiedAt;

    @Column(name = "CREATED_AT")
    private String createdAt;

    @Column(name = "UPDATED_AT")
    private String updatedAt;
    
    @Column(name = "USER_NAME")
    private String userName;
}
