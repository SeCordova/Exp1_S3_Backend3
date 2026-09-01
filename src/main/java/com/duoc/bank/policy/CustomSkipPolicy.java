package com.duoc.bank.policy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.step.skip.SkipLimitExceededException;
import org.springframework.batch.core.step.skip.SkipPolicy;
import org.springframework.batch.item.file.FlatFileParseException;

import com.duoc.bank.exception.InvalidDataException;


public class CustomSkipPolicy implements SkipPolicy {

    private static final Logger log = LoggerFactory.getLogger(CustomSkipPolicy.class);

    private static final long MAX_SKIPS = 1000;

    @Override
    public boolean shouldSkip(Throwable throwable, long skipCount) throws SkipLimitExceededException {
        if (throwable instanceof FlatFileParseException || throwable instanceof InvalidDataException) {
            if (skipCount < MAX_SKIPS) {
                log.warn("CustomSkipPolicy - Excepcion omitida [{}]: {}", nombreCorto(throwable),
                        throwable.getMessage());
                return true;
            }
            log.error("CustomSkipPolicy - Limite de omisiones ({}) superado", MAX_SKIPS);
            return false;
        }
        log.error("CustomSkipPolicy - Excepcion NO omitible: {}", throwable.getMessage());
        return false;
    }

    private String nombreCorto(Throwable throwable) {
        return throwable.getClass().getSimpleName();
    }
}
