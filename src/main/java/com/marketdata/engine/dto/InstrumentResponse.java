
package com.marketdata.engine.dto;

import com.marketdata.engine.model.AssetClass;

public class InstrumentResponse {

    private Long id;
    private String symbol;
    private String name;
    private AssetClass assetClass;
    private String baseCurrency;
    private String quoteCurrency;
    private boolean active;

    public InstrumentResponse(
            Long id,
            String symbol,
            String name,
            AssetClass assetClass,
            String baseCurrency,
            String quoteCurrency,
            boolean active
    ) {
        this.id = id;
        this.symbol = symbol;
        this.name = name;
        this.assetClass = assetClass;
        this.baseCurrency = baseCurrency;
        this.quoteCurrency = quoteCurrency;
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getName() {
        return name;
    }

    public AssetClass getAssetClass() {
        return assetClass;
    }

    public String getBaseCurrency() {
        return baseCurrency;
    }

    public String getQuoteCurrency() {
        return quoteCurrency;
    }

    public boolean isActive() {
        return active;
    }
}
