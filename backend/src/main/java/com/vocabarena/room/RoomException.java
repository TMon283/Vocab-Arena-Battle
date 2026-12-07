package com.vocabarena.room;

public class RoomException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public enum Reason { NOT_FOUND, FULL, REMOVED, NOT_HOST, NOT_FULL, NOT_MEMBER, TOO_MANY_ATTEMPTS, IN_MATCH }

    private final Reason reason;

    public RoomException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
