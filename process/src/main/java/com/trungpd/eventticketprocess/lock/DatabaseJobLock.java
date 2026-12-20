package com.trungpd.eventticketprocess.lock;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

@Component
public class DatabaseJobLock {

    private final EntityManager entityManager;
    private final TransactionTemplate transactionTemplate;

    public DatabaseJobLock(EntityManager entityManager, TransactionTemplate transactionTemplate) {
        this.entityManager = entityManager;
        this.transactionTemplate = transactionTemplate;
    }

    public <T> T execute(long lockId, Supplier<T> job, T skippedResult) {
        return transactionTemplate.execute(status -> {
            Boolean acquired = (Boolean) entityManager.createNativeQuery(
                            "SELECT pg_try_advisory_xact_lock(:lockId)", Boolean.class)
                    .setParameter("lockId", lockId)
                    .getSingleResult();
            return Boolean.TRUE.equals(acquired) ? job.get() : skippedResult;
        });
    }
}
