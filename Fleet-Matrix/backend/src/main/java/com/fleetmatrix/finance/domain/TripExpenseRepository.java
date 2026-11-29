package com.fleetmatrix.finance.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TripExpenseRepository extends JpaRepository<TripExpense, UUID> {

    List<TripExpense> findByShipmentId(UUID shipmentId);
}
