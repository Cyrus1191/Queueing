package com.katabox.queueing.model;

/**
 * Lightweight ticket model — no heavy objects for low-RAM devices.
 */
public final class Ticket {

    public enum Status {
        WAITING,
        CALLED,
        DONE,
        SKIPPED
    }

    private final String number;
    private final ServiceType service;
    private final long createdAt;
    private Status status;
    private int counterId;
    private long calledAt;

    public Ticket(String number, ServiceType service, long createdAt) {
        this.number = number;
        this.service = service;
        this.createdAt = createdAt;
        this.status = Status.WAITING;
        this.counterId = 0;
        this.calledAt = 0L;
    }

    public String getNumber() {
        return number;
    }

    public ServiceType getService() {
        return service;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public int getCounterId() {
        return counterId;
    }

    public void setCounterId(int counterId) {
        this.counterId = counterId;
    }

    public long getCalledAt() {
        return calledAt;
    }

    public void setCalledAt(long calledAt) {
        this.calledAt = calledAt;
    }
}
