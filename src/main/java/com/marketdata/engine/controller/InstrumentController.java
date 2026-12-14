
package com.marketdata.engine.controller;

import com.marketdata.engine.dto.CreateInstrumentRequest;
import com.marketdata.engine.dto.InstrumentResponse;
import com.marketdata.engine.service.InstrumentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/instruments")
public class InstrumentController {

    private final InstrumentService instrumentService;

    public InstrumentController(InstrumentService instrumentService) {
        this.instrumentService = instrumentService;
    }

    @GetMapping
    public List<InstrumentResponse> getAllInstruments() {
        return instrumentService.getAllInstruments();
    }

    @PostMapping
    public InstrumentResponse createInstrument(
            @Valid @RequestBody CreateInstrumentRequest request) {

        return instrumentService.createInstrument(request);
    }
}
