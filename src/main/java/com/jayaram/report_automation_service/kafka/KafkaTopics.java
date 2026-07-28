package com.jayaram.report_automation_service.kafka;

/**
 * Central Kafka topic names used by the application.
 */
public final class KafkaTopics {

    public static final String EMAIL_TOPIC = "report-automation.email";
    public static final String REPORT_TOPIC = "report-automation.report";
    public static final String EMAIL_DLQ_TOPIC = "report-automation.email.dlq";

    private KafkaTopics() {
    }
}
