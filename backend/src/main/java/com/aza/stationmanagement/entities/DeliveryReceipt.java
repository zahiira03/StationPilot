package com.aza.stationmanagement.entities;
import com.aza.stationmanagement.entities.enums.DeliveryStatus;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.*;
@Entity @Table(name="delivery_receipts") @Getter @Setter @NoArgsConstructor
public class DeliveryReceipt {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,unique=true,length=50) private String code;
 @Column(name="supplier_delivery_note",nullable=false,length=100) private String supplierDeliveryNote;
 @Column(name="truck_plate_number",nullable=false,length=50) private String truckPlateNumber;
 @Column(name="trailer_number",length=50) private String trailerNumber;
 @Column(name="driver_name",length=150) private String driverName;
 @Column(name="arrival_at") private LocalDateTime arrivalAt;
 @Column(name="unloading_started_at") private LocalDateTime unloadingStartedAt;
 @Column(name="unloading_ended_at") private LocalDateTime unloadingEndedAt;
 @Column(name="created_at",nullable=false) private LocalDateTime createdAt;
 @Column(name="submitted_at") private LocalDateTime submittedAt;
 @Column(name="validated_at") private LocalDateTime validatedAt;
 @Column(name="rejected_at") private LocalDateTime rejectedAt;
 @Column(name="tolerance_percentage",nullable=false) private double tolerancePercentage;
 @Column(length=1000) private String remarks;
 @Column(name="issue_report",length=1000) private String issueReport;
 @Column(name="decision_reason",length=1000) private String decisionReason;
 @Enumerated(EnumType.STRING) @Column(name="delivery_status",nullable=false) private DeliveryStatus deliveryStatus;
 @Version @Column(nullable=false) private long version;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="supplier_id",nullable=false) private Supplier supplier;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="station_id",nullable=false) private Station station;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="created_by_id",nullable=false) private AppUser createdBy;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="validated_by_id") private AppUser validatedBy;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="rejected_by_id") private AppUser rejectedBy;
 @OneToMany(mappedBy="deliveryReceipt",cascade=CascadeType.ALL,orphanRemoval=true) private List<ReceptionDetail> receptionDetails=new ArrayList<>();
}
