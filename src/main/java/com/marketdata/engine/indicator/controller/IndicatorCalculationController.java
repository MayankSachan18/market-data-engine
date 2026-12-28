
package com.marketdata.engine.indicator.controller;

import com.marketdata.engine.indicator.model.IndicatorCalculationResult;
import com.marketdata.engine.indicator.service.IndicatorCalculationService;
import com.marketdata.engine.indicator.service.PivotPointCalculationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/indicators")
public class IndicatorCalculationController {

    private final IndicatorCalculationService calculationService;
    private final PivotPointCalculationService pivotCalculationService;

    public IndicatorCalculationController(
            IndicatorCalculationService calculationService,
            PivotPointCalculationService pivotCalculationService
    ) {
        this.calculationService = calculationService;
        this.pivotCalculationService = pivotCalculationService;
    }

    @PostMapping("/calculate")
    public ResponseEntity<IndicatorCalculationResponse> calculateIndicators(
            @RequestBody IndicatorCalculationRequest request
    ) {

        IndicatorCalculationResult result =
                calculationService.calculateIndicators(
                        request.instrumentId(),
                        request.timeframe(),
                        request.priceType(),
                        request.fromTime(),
                        request.toTime()
                );

        return ResponseEntity.ok(
                new IndicatorCalculationResponse(
                        "COMPLETED",
                        result.runId(),
                        result.candlesProcessed(),
                        "Indicator calculation completed successfully."
                )
        );
    }

    @PostMapping("/pivots/calculate")
    public ResponseEntity<PivotCalculationResponse> calculatePivots(
            @RequestBody PivotCalculationRequest request
    ) {

        long calculated = pivotCalculationService.calculate(
                request.instrumentId(),
                request.priceType(),
                request.pivotPeriod(),
                request.fromTime(),
                request.toTime()
        );

        return ResponseEntity.ok(
                new PivotCalculationResponse(
                        "COMPLETED",
                        calculated,
                        request.pivotPeriod(),
                        "Pivot point calculation completed successfully."
                )
        );
    }
}
