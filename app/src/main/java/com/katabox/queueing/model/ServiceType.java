package com.katabox.queueing.model;

/**
 * Queue service categories shown on kiosk / counter.
 */
public enum ServiceType {
    GENERAL('A', "General"),
    PRIORITY('B', "Priority"),
    PAYMENT('C', "Payment");

    private final char prefix;
    private final String label;

    ServiceType(char prefix, String label) {
        this.prefix = prefix;
        this.label = label;
    }

    public char getPrefix() {
        return prefix;
    }

    public String getLabel() {
        return label;
    }

    public static ServiceType fromPrefix(char prefix) {
        for (ServiceType type : values()) {
            if (type.prefix == prefix) {
                return type;
            }
        }
        return GENERAL;
    }
}
