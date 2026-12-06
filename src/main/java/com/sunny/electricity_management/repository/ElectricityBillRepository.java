
package com.sunny.electricity_management.repository;

import com.sunny.electricity_management.model.ElectricityBill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ElectricityBillRepository
        extends JpaRepository<ElectricityBill, Long> {

    List<ElectricityBill> findAllByOrderByCreatedAtDesc();

    List<ElectricityBill> findByConsumerIdOrderByCreatedAtDesc(
            Long consumerId);

    long countByPaymentStatusIgnoreCase(String paymentStatus);

    @Query("SELECT COALESCE(SUM(b.amount), 0) FROM ElectricityBill b")
    Double getTotalBilledAmount();

    @Query("""
        SELECT COALESCE(SUM(b.amount), 0)
        FROM ElectricityBill b
        WHERE UPPER(b.paymentStatus) = UPPER(:status)
        """)
    Double getAmountByPaymentStatus(@Param("status") String status);

    // Advanced bill search and filters
    @Query("""
        SELECT b
        FROM ElectricityBill b
        WHERE
            (
                :query = ''
                OR LOWER(b.consumer.name) LIKE LOWER(CONCAT('%', :query, '%'))
                OR LOWER(b.consumer.meterNumber) LIKE LOWER(CONCAT('%', :query, '%'))
            )
            AND (
                :billMonth = ''
                OR b.billMonth = :billMonth
            )
            AND (
                :status = ''
                OR UPPER(b.paymentStatus) = UPPER(:status)
            )
        ORDER BY b.createdAt DESC
        """)
    List<ElectricityBill> searchBills(
            @Param("query") String query,
            @Param("billMonth") String billMonth,
            @Param("status") String status);
    boolean existsByConsumerIdAndBillMonth(Long consumerId, String billMonth);
}

