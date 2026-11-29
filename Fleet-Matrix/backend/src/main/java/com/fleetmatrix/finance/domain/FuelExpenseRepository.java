package com.fleetmatrix.finance.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FuelExpenseRepository extends JpaRepository<FuelExpense, UUID> {

    List<FuelExpense> findByVehicleId(UUID vehicleId);

    List<FuelExpense> findByExpenseDateBetween(LocalDate from, LocalDate to);
}
