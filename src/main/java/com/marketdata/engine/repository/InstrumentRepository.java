
package com.marketdata.engine.repository;

import com.marketdata.engine.entity.Instrument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InstrumentRepository extends JpaRepository<Instrument, Long> {

    boolean existsBySymbol(String symbol);

}
