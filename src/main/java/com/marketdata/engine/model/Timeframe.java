
package com.marketdata.engine.model;

public enum Timeframe {

    S1(1),
    M1(60),
    M5(300),
    M15(900),
    M30(1800),
    H1(3600),
    H4(14400),
    D1(86400),
    W1(604800),
    MN1(0);

    private final long seconds;

    Timeframe(long seconds) {
        this.seconds = seconds;
    }

    public long getSeconds() {
        return seconds;
    }

    public boolean isSourceTimeframe() {
        return this == S1;
    }

    public boolean isCalendarBased() {
        return this == MN1;
    }
}
