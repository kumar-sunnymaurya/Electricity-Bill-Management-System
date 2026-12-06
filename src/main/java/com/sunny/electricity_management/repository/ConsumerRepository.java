
package com.sunny.electricity_management.repository;

import com.sunny.electricity_management.model.Consumer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ConsumerRepository extends JpaRepository<Consumer, Long> {

    // Search consumers by name or meter number
    List<Consumer> findByNameContainingIgnoreCaseOrMeterNumberContainingIgnoreCase(
            String name, String meterNumber);

    // Check duplicate meter number
    boolean existsByMeterNumber(String meterNumber);

    // Check duplicate meter number excluding current consumer
    boolean existsByMeterNumberAndIdNot(String meterNumber, Long id);

    // Find active consumers
    List<Consumer> findByActiveTrue();

    // Find inactive consumers
    List<Consumer> findByActiveFalse();

    // Count active consumers
    long countByActiveTrue();

    // Count inactive consumers
    long countByActiveFalse();
}
