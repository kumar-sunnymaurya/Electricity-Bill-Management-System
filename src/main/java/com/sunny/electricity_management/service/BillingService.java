package com.sunny.electricity_management.service;

import com.sunny.electricity_management.model.Consumer;
import com.sunny.electricity_management.model.ElectricityBill;
import com.sunny.electricity_management.repository.ConsumerRepository;
import com.sunny.electricity_management.repository.ElectricityBillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BillingService {

    private final ConsumerRepository consumerRepository;
    private final ElectricityBillRepository billRepository;

    public BillingService(
            ConsumerRepository consumerRepository,
            ElectricityBillRepository billRepository) {
        this.consumerRepository = consumerRepository;
        this.billRepository = billRepository;
    }

    public double calculateBill(double units) {
        if (units < 0) {
            throw new IllegalArgumentException("Units cannot be negative");
        }

        double amount;

        if (units <= 100) {
            amount = units * 3;
        } else if (units <= 200) {
            amount = (100 * 3) + ((units - 100) * 5);
        } else {
            amount = (100 * 3) + (100 * 5)
                    + ((units - 200) * 7);
        }

        return amount + 50; // Sample fixed charge
    }

    @Transactional
    public ElectricityBill generateBill(
            Long consumerId,
            double previousReading,
            double currentReading,
            String billMonth) {

        if (previousReading < 0 || currentReading < previousReading) {
            throw new IllegalArgumentException(
                    "Current reading must be >= previous reading");
        }

        if (billMonth == null || billMonth.isBlank()) {
            throw new IllegalArgumentException("Bill month is required");
        }

        Consumer consumer = consumerRepository.findById(consumerId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Consumer not found"));

        String normalizedBillMonth = billMonth.trim();

        boolean duplicateExists =
                billRepository.existsByConsumerIdAndBillMonth(
                        consumerId, normalizedBillMonth);

        if (duplicateExists) {
            throw new IllegalArgumentException(
                    "Bill already exists for this consumer and month.");
        }
        double units = currentReading - previousReading;

        ElectricityBill bill = new ElectricityBill();
        bill.setConsumer(consumer);
        bill.setPreviousReading(previousReading);
        bill.setCurrentReading(currentReading);
        bill.setUnitsConsumed(units);
        bill.setAmount(calculateBill(units));
        bill.setBillMonth(normalizedBillMonth);
        bill.setPaymentStatus("UNPAID");

        return billRepository.save(bill);
    }

    @Transactional
    public ElectricityBill markAsPaid(
            Long billId,
            String paymentMode,
            String transactionReference) {

        ElectricityBill bill = billRepository.findById(billId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Bill not found"));

        if ("PAID".equalsIgnoreCase(bill.getPaymentStatus())) {
            throw new IllegalArgumentException(
                    "This bill has already been paid.");
        }

        if (paymentMode == null || paymentMode.isBlank()) {
            throw new IllegalArgumentException("Payment mode is required.");
        }

        String normalizedMode = paymentMode.trim().toUpperCase();

        if (!normalizedMode.equals("CASH")
                && !normalizedMode.equals("UPI")
                && !normalizedMode.equals("BANK_TRANSFER")) {
            throw new IllegalArgumentException("Invalid payment mode.");
        }

        String reference = transactionReference == null
                ? ""
                : transactionReference.trim();

        if (!normalizedMode.equals("CASH") && reference.isBlank()) {
            throw new IllegalArgumentException(
                    "Transaction reference is required for this payment mode.");
        }

        bill.setPaymentMode(normalizedMode);
        bill.setTransactionReference(
                reference.isBlank() ? null : reference);
        bill.setPaymentDate(java.time.LocalDateTime.now());
        bill.setPaymentStatus("PAID");

        return billRepository.save(bill);
    }
}

