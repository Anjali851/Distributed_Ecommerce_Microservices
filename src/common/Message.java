package common;

import java.io.Serializable;
import java.util.UUID;

public class Message implements Serializable {
    private static final long serialVersionUID = 1L;

    private String requestId;
    private MessageType type;
    private String sender;
    private String recipient;
    private Object payload;
    private boolean success;
    private String message;
    private long timestamp;

    public Message(MessageType type, String sender, String recipient, Object payload) {
        this.requestId = UUID.randomUUID().toString().substring(0, 8);
        this.type = type;
        this.sender = sender;
        this.recipient = recipient;
        this.payload = payload;
        this.success = true;
        this.message = "OK";
        this.timestamp = System.currentTimeMillis();
    }

    public static Message success(MessageType type, String sender, String recipient, Object payload, String message) {
        Message msg = new Message(type, sender, recipient, payload);
        msg.success = true;
        msg.message = message;
        return msg;
    }

    public static Message error(MessageType type, String sender, String recipient, String errorMessage) {
        Message msg = new Message(type, sender, recipient, null);
        msg.success = false;
        msg.message = errorMessage;
        return msg;
    }

    public String getRequestId() {
        return requestId;
    }

    public MessageType getType() {
        return type;
    }

    public void setType(MessageType type) {
        this.type = type;
    }

    public String getSender() {
        return sender;
    }

    public String getRecipient() {
        return recipient;
    }

    public Object getPayload() {
        return payload;
    }

    public void setPayload(Object payload) {
        this.payload = payload;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public long getTimestamp() {
        return timestamp;
    }

    @Override
    public String toString() {
        return String.format("Msg[req=%s, type=%s, from=%s, to=%s, success=%s, desc=%s]",
                requestId, type, sender, recipient, success, message);
    }
}
