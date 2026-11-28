package com.finance.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.finance.entity.FinovaKYCDetails;

@Repository
public interface FinKYCRepository extends JpaRepository<FinovaKYCDetails, String> {

	@Query("SELECT k FROM FinovaKYCDetails k WHERE k.kycStatus = 'P'")
	List<FinovaKYCDetails> findPendingKYC();

	@Query("SELECT k FROM FinovaKYCDetails k WHERE k.userId = :userId ORDER BY k.createdAt DESC")
	FinovaKYCDetails findTopByUserIdOrderByCreatedAtDesc(@Param("userId") String userId);
}
