package com.roommatefinder.model;

public class MessageRecord {
    private String id;
    private String matchRequestId;
    private String senderId;
    private String receiverId;
    private String targetUserId;
    private String content;
    private String recordType;
    private String sentAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getMatchRequestId() { return matchRequestId; }
    public void setMatchRequestId(String matchRequestId) { this.matchRequestId = matchRequestId; }
    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }
    public String getReceiverId() { return receiverId; }
    public void setReceiverId(String receiverId) { this.receiverId = receiverId; }
    public String getTargetUserId() { return targetUserId; }
    public void setTargetUserId(String targetUserId) { this.targetUserId = targetUserId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getRecordType() { return recordType; }
    public void setRecordType(String recordType) { this.recordType = recordType; }
    public String getSentAt() { return sentAt; }
    public void setSentAt(String sentAt) { this.sentAt = sentAt; }
}
