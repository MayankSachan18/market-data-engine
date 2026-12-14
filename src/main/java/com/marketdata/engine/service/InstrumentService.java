
package com.marketdata.engine.service;

import com.marketdata.engine.dto.CreateInstrumentRequest;
import com.marketdata.engine.dto.InstrumentResponse;
import com.marketdata.engine.entity.Instrument;
import com.marketdata.engine.repository.InstrumentRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class InstrumentService {

    private final InstrumentRepository instrumentRepository;

    public InstrumentService(InstrumentRepository instrumentRepository) {
        this.instrumentRepository = instrumentRepository;
    }


    public List<InstrumentResponse> getAllInstruments() {
        return instrumentRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }


    public InstrumentResponse createInstrument(
            CreateInstrumentRequest request) {

        String symbol = request.getSymbol().trim().toUpperCase();

        if (instrumentRepository.existsBySymbol(symbol)) {
            throw new IllegalArgumentException(
                    "Instrument already exists: " + symbol
            );
        }

        Instrument instrument = new Instrument();

        instrument.setSymbol(symbol);
        instrument.setName(request.getName().trim());
        instrument.setAssetClass(request.getAssetClass());
        instrument.setBaseCurrency(request.getBaseCurrency());
        instrument.setQuoteCurrency(request.getQuoteCurrency());

        instrument.setActive(
                request.getActive() == null || request.getActive()
        );

        Instrument savedInstrument =
                instrumentRepository.save(instrument);

        return convertToResponse(savedInstrument);
    }

    private InstrumentResponse convertToResponse(
            Instrument instrument) {

        return new InstrumentResponse(
                instrument.getId(),
                instrument.getSymbol(),
                instrument.getName(),
                instrument.getAssetClass(),
                instrument.getBaseCurrency(),
                instrument.getQuoteCurrency(),
                instrument.isActive()
        );
    }
}
