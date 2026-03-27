package com.gateway.api.filter;

public final class FilterOrder {
    public static final int CORRELATION_ID = 1;
    public static final int AUTHENTICATION = 2;
    public static final int RATE_LIMIT = 3;
    public static final int CIRCUIT_BREAKER = 4;
    public static final int LOGGING = 5;
    public static final int PROXY = 6;

    private FilterOrder() {}
}
