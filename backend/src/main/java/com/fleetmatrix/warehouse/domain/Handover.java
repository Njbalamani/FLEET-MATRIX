package com.fleetmatrix.warehouse.domain;

import com.fleetmatrix.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "handovers")
@Getter
@Setter
@NoArgsConstructor
public class Handover extends BaseEntity {

    @Column(name = "dispatch_id", columnDefinition = "uuid")
    private UUID dispatchId;

    @Column(name = "shipment_id", nullable = false, columnDefinition = "uuid")
    private UUID shipmentId;

    @Column(name = "handed_over_at", nullable = false)
    private Instant handedOverAt;

    @Column(name = "received_by", length = 120)
    private String receivedBy;

    @Column(name = "notes")
    private String notes;
}
