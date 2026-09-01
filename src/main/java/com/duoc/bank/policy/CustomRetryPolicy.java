package com.duoc.bank.policy;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.retry.RetryContext;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.transaction.CannotCreateTransactionException;


public class CustomRetryPolicy extends SimpleRetryPolicy {

    private static final Logger log = LoggerFactory.getLogger(CustomRetryPolicy.class);

    private static final int MAX_INTENTOS = 3;

    public CustomRetryPolicy() {
        super(MAX_INTENTOS, Map.of(
                DataAccessException.class, true,
                CannotCreateTransactionException.class, true
        ), true);
    }

    @Override
    public void registerThrowable(RetryContext context, Throwable throwable) {
        log.warn("CustomRetryPolicy - Reintento ante error transitorio: {}", throwable.getMessage());
        super.registerThrowable(context, throwable);
    }
}
