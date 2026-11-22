package com.finance.utils;

import org.springframework.stereotype.Component;
import com.finance.repository.FinUserRepository;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class FinovaErrorMessage {

	private final HttpSession httpSession;
	private final FinUserRepository finUserRepository;
    
    public FinovaErrorMessage(HttpSession httpSession, FinUserRepository finUserRepository) {
    	this.httpSession = httpSession;
    	this.finUserRepository = finUserRepository;
    }

    public String setResponseData(String respCode) {
        log.trace("[" + this.httpSession.getId() + "] ==> Settig customer response [" + respCode + "]");
        String errorMessage = null;
        try {
        	errorMessage = this.finUserRepository.getCustResponseDesc(respCode);
        } catch (Exception ex) {
            log.trace("[" + this.httpSession.getId() + "] ==> Exception while response selection");
            ex.printStackTrace();
        }
		return errorMessage;
    }
}
