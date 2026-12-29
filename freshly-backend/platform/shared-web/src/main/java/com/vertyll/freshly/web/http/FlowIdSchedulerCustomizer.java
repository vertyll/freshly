package com.vertyll.freshly.web.http;

import java.util.UUID;

import org.slf4j.MDC;
import org.springframework.boot.task.SimpleAsyncTaskSchedulerCustomizer;
import org.springframework.scheduling.concurrent.SimpleAsyncTaskScheduler;
import org.springframework.stereotype.Component;

/**
 * Has each run of a scheduled job logged under a flow id of its own, since no request began it.
 */
@Component
class FlowIdSchedulerCustomizer implements SimpleAsyncTaskSchedulerCustomizer {

    @Override
    public void customize(SimpleAsyncTaskScheduler scheduler) {
        scheduler.setTaskDecorator(FlowIdSchedulerCustomizer::underAnIdOfItsOwn);
    }

    private static Runnable underAnIdOfItsOwn(Runnable run) {
        return () -> {
            MDC.put(FlowIdFilter.LOG_KEY, UUID.randomUUID().toString());
            try {
                run.run();
            } finally {
                MDC.remove(FlowIdFilter.LOG_KEY);
            }
        };
    }
}
