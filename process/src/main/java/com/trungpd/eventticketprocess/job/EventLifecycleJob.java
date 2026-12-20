package com.trungpd.eventticketprocess.job;

import com.trungpd.eventticketprocess.lock.DatabaseJobLock;
import com.trungpd.eventticketprocess.repository.EventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class EventLifecycleJob {
    private static final Logger log = LoggerFactory.getLogger(EventLifecycleJob.class);
    private final EventRepository eventRepository;
    private final DatabaseJobLock jobLock;

    public EventLifecycleJob(EventRepository eventRepository, DatabaseJobLock jobLock) {
        this.eventRepository = eventRepository;
        this.jobLock = jobLock;
    }

    @Scheduled(cron = "0 * * * * *")
    public void startEvents() {
        int count = jobLock.execute(1_002L, eventRepository::startDueEvents, 0);
        if (count > 0) log.info("Started {} event(s)", count);
    }

    @Scheduled(cron = "0 */5 * * * *")
    public void closeEvents() {
        int count = jobLock.execute(1_003L, eventRepository::closeFinishedEvents, 0);
        if (count > 0) log.info("Closed {} event(s)", count);
    }
}
