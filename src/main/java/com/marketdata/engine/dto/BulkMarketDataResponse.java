
package com.marketdata.engine.dto;

public class BulkMarketDataResponse {

    private int receivedCount;
    private int insertedCount;
    private int skippedCount;

    public BulkMarketDataResponse(
            int receivedCount,
            int insertedCount,
            int skippedCount
    ) {
        this.receivedCount = receivedCount;
        this.insertedCount = insertedCount;
        this.skippedCount = skippedCount;
    }

    public int getReceivedCount() {
        return receivedCount;
    }

    public int getInsertedCount() {
        return insertedCount;
    }

    public int getSkippedCount() {
        return skippedCount;
    }
}
