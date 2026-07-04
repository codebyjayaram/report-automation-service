package com.jayaram.report_automation_service.dto;

public class SendEmailResponse {

    private String message;
    private String to;
    private String attachmentFileName;

    public SendEmailResponse() {
    }

    public SendEmailResponse(String message, String to, String attachmentFileName) {
        this.message = message;
        this.to = to;
        this.attachmentFileName = attachmentFileName;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getTo() {
        return to;
    }

    public void setTo(String to) {
        this.to = to;
    }

    public String getAttachmentFileName() {
        return attachmentFileName;
    }

    public void setAttachmentFileName(String attachmentFileName) {
        this.attachmentFileName = attachmentFileName;
    }
}

