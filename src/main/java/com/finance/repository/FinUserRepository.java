package com.finance.repository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Repository
public class FinUserRepository {

	@Autowired
	private EntityManager entityManager;
	
	public String getCustResponseDesc(String respCode) {
		log.trace("Getting Customer resp for : " + respCode);
		String respDesc = null;
		String queryString = "SELECT RESPONSE_MESSAGE FROM FIN_CUST_RESPONSE WHERE RESPONSE_CODE = :respCode";
		Query query = this.entityManager.createNativeQuery(queryString);
		query.setParameter("respCode", respCode);
		try {
			log.trace("Before Executing Query");
			respDesc = (String) query.getSingleResult();
			log.trace("After Executing Query");
		} catch (Exception ex) {
			log.trace("Exception occured while getting Response Info");
			ex.printStackTrace();
			System.out.println("Exception while getting Response Info");
			return null;
		}
		return respDesc;
	}

}
