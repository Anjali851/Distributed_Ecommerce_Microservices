package common;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Simulates an Apache Kafka-like event streaming bus for distributed event logging.
 * Implements the Publish-Subscribe paradigm from Flipkart's architecture.
 * Events are published to topics with partition keys and stored in a shared in-memory log.
 */
public class KafkaEventBus {
    private static final List<Map<String, String>> eventLog = Collections.synchronizedList(new ArrayList<>());
    private static final int MAX_EVENTS = 200;

    /**
     * Publish an event to a Kafka topic with partition routing.
     * Simulates Flipkart's FDP (Flipkart Data Platform) event streaming.
     */
    public static void publish(String topic, int partition, String eventType, String message) {
        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS").format(new Date());
        System.out.printf("  ⚡ [Kafka EventBus] [%s] Topic: %-18s | P%d | %-22s | %s\n",
                timestamp, topic, partition, eventType, message);

        Map<String, String> event = new LinkedHashMap<>();
        event.put("timestamp", timestamp);
        event.put("topic", topic);
        event.put("partition", String.valueOf(partition));
        event.put("eventType", eventType);
        event.put("message", message);
        eventLog.add(event);

        // Ring buffer: keep only the most recent events
        while (eventLog.size() > MAX_EVENTS) {
            eventLog.remove(0);
        }
    }

    /**
     * Retrieve all recent events from the event log.
     */
    public static List<Map<String, String>> getRecentEvents() {
        return new ArrayList<>(eventLog);
    }

    /**
     * Retrieve a limited number of recent events.
     */
    public static List<Map<String, String>> getRecentEvents(int limit) {
        List<Map<String, String>> all = new ArrayList<>(eventLog);
        if (all.size() <= limit) return all;
        return all.subList(all.size() - limit, all.size());
    }
}
