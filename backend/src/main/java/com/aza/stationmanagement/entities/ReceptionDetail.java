package com.aza.stationmanagement.entities;
import com.aza.stationmanagement.entities.enums.ReceptionDetailStatus;
import jakarta.persistence.*;
import lombok.*;
@Entity @Table(name="reception_details") @Getter @Setter @NoArgsConstructor
public class ReceptionDetail {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="document_quantity",nullable=false) private double documentQuantity;
 @Column(name="meter_quantity") private Double meterQuantity;
 @Column(name="measured_quantity") private Double measuredQuantity;
 @Column(name="accepted_quantity") private Double acceptedQuantity;
 @Column(name="difference_quantity") private Double differenceQuantity;
 @Column(name="difference_percentage") private Double differencePercentage;
 @Column(name="within_tolerance") private Boolean withinTolerance;
 @Column(name="compartment_number",length=50) private String compartmentNumber;
 @Column(name="remarks",length=500) private String remarks;
 @Enumerated(EnumType.STRING) @Column(name="detail_status",nullable=false) private ReceptionDetailStatus detailStatus;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="delivery_receipt_id",nullable=false) private DeliveryReceipt deliveryReceipt;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="tank_id",nullable=false) private Tank tank;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="before_measure_id") private TankMeasure beforeMeasure;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="after_measure_id") private TankMeasure afterMeasure;
}
