
package com.sunny.electricity_management.controller;

import com.sunny.electricity_management.service.BillPdfService;
import com.sunny.electricity_management.model.Consumer;
import com.sunny.electricity_management.model.ElectricityBill;
import com.sunny.electricity_management.repository.ConsumerRepository;
import com.sunny.electricity_management.repository.ElectricityBillRepository;
import com.sunny.electricity_management.service.BillingService;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class HomeController {

    private final ConsumerRepository consumerRepository;
    private final ElectricityBillRepository billRepository;
    private final BillingService billingService;
    private final BillPdfService billPdfService;

    public HomeController(
            ConsumerRepository consumerRepository,
            ElectricityBillRepository billRepository,
            BillingService billingService,
            BillPdfService billPdfService) {

        this.consumerRepository = consumerRepository;
        this.billRepository = billRepository;
        this.billingService = billingService;
        this.billPdfService = billPdfService;
    }

    // Dashboard
    @GetMapping("/")
    public String home(Model model) {

        addDashboardData(model);
        return "index";
    }

    // Consumer registration form
    @GetMapping("/consumers/new")
    public String consumerForm(Model model) {
        model.addAttribute("consumer", new Consumer());
        return "consumer-form";
    }

    // Save consumer
    @PostMapping("/consumers")
    public String saveConsumer(
            @ModelAttribute Consumer consumer,
            RedirectAttributes redirectAttributes) {

        if (consumerRepository.existsByMeterNumber(
                consumer.getMeterNumber())) {

            redirectAttributes.addFlashAttribute(
                    "error", "Meter number already registered.");

            return "redirect:/consumers/new";
        }

        consumerRepository.save(consumer);

        redirectAttributes.addFlashAttribute(
                "message", "Consumer registered successfully.");

        return "redirect:/";
    }


    // Deactivate consumer
    @PostMapping("/consumers/{id}/deactivate")
    public String deactivateConsumer(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        Consumer consumer = consumerRepository.findById(id).orElse(null);

        if (consumer == null) {
            redirectAttributes.addFlashAttribute("error", "Consumer not found.");
            return "redirect:/consumers/search";
        }

        consumer.setActive(false);
        consumerRepository.save(consumer);

        redirectAttributes.addFlashAttribute(
                "message", "Consumer deactivated successfully.");

        return "redirect:/consumers/search";
    }

    // Reactivate consumer
    @PostMapping("/consumers/{id}/reactivate")
    public String reactivateConsumer(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        Consumer consumer = consumerRepository.findById(id).orElse(null);

        if (consumer == null) {
            redirectAttributes.addFlashAttribute("error", "Consumer not found.");
            return "redirect:/consumers/search";
        }

        consumer.setActive(true);
        consumerRepository.save(consumer);

        redirectAttributes.addFlashAttribute(
                "message", "Consumer reactivated successfully.");

        return "redirect:/consumers/search";
    }
    // Meter reading form
    @GetMapping("/meter-reading")
    public String meterReading(Model model) {
        model.addAttribute("consumers", consumerRepository.findAll());
        return "meter-reading";
    }

    // Generate bill
    @PostMapping("/bills/generate")
    public String generateBill(
            @RequestParam Long consumerId,
            @RequestParam double previousReading,
            @RequestParam double currentReading,
            @RequestParam String billMonth,
            RedirectAttributes redirectAttributes) {

        try {
            billingService.generateBill(
                    consumerId,
                    previousReading,
                    currentReading,
                    billMonth);

            redirectAttributes.addFlashAttribute(
                    "message", "Bill generated successfully.");

            return "redirect:/bills";

        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute(
                    "error", ex.getMessage());

            return "redirect:/meter-reading";
        }
    }

    // Bill history
    @GetMapping("/bills")
    public String bills(Model model) {
        model.addAttribute(
                "bills",
                billRepository.findAllByOrderByCreatedAtDesc());

        return "bills";
    }

    // Search consumers
    @GetMapping("/consumers/search")
    public String searchConsumers(
            @RequestParam(required = false, defaultValue = "") String query,
            Model model) {

        model.addAttribute("query", query);

        model.addAttribute(
                "consumers",
                consumerRepository
                        .findByNameContainingIgnoreCaseOrMeterNumberContainingIgnoreCase(
                                query, query));

        return "consumer-search";
    }

    // Record bill payment
    @PostMapping("/bills/{id}/pay")
    public String markPaid(
            @PathVariable Long id,
            @RequestParam String paymentMode,
            @RequestParam(required = false) String transactionReference,
            RedirectAttributes redirectAttributes) {

        try {
            billingService.markAsPaid(
                    id, paymentMode, transactionReference);

            redirectAttributes.addFlashAttribute(
                    "message", "Payment recorded successfully.");

        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute(
                    "error", ex.getMessage());
        }

        return "redirect:/bills";
    }
    // Download bill PDF
    @GetMapping("/bills/{id}/pdf")
    public ResponseEntity<byte[]> downloadBillPdf(@PathVariable Long id) {

        try {
            byte[] pdf = billPdfService.generateBillPdf(id);

            return ResponseEntity.ok()
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=bill-" + id + ".pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdf);

        } catch (IllegalArgumentException ex) {
            return ResponseEntity.notFound().build();

        } catch (Exception ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    // Download payment receipt PDF
    @GetMapping("/bills/{id}/receipt")
    public ResponseEntity<byte[]> downloadPaymentReceipt(@PathVariable Long id) {
        try {
            byte[] pdf = billPdfService.generatePaymentReceiptPdf(id);

            return ResponseEntity.ok()
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=payment-receipt-" + id + ".pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdf);

        } catch (IllegalArgumentException ex) {
            return ResponseEntity.notFound().build();

        } catch (Exception ex) {
            return ResponseEntity.internalServerError().build();
        }
    }
    // Reports Dashboard
    @GetMapping("/reports")
    public String reports(Model model) {

        addDashboardData(model);

        return "reports";
    }

    // Export bills as CSV
    @GetMapping("/reports/export")
    public ResponseEntity<byte[]> exportBillsCsv() {

        List<ElectricityBill> bills =
                billRepository.findAllByOrderByCreatedAtDesc();

        StringBuilder csv = new StringBuilder();
        csv.append('\uFEFF');

        csv.append("Bill ID,Consumer Name,Meter Number,Bill Month,")
           .append("Previous Reading,Current Reading,Units Consumed,")
           .append("Amount,Payment Status\n");

        for (ElectricityBill bill : bills) {

            csv.append(bill.getId()).append(",");
            csv.append(csvEscape(bill.getConsumer().getName())).append(",");
            csv.append(csvEscape(bill.getConsumer().getMeterNumber())).append(",");
            csv.append(csvEscape(bill.getBillMonth())).append(",");
            csv.append(bill.getPreviousReading()).append(",");
            csv.append(bill.getCurrentReading()).append(",");
            csv.append(bill.getUnitsConsumed()).append(",");
            csv.append(bill.getAmount()).append(",");
            csv.append(csvEscape(bill.getPaymentStatus())).append("\n");
        }

        byte[] csvBytes = csv.toString().getBytes(StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=electricity-bills.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csvBytes);
    }

    // Application Settings
    @GetMapping("/settings")
    public String settings() {
        return "settings";
    }
    // Shared dashboard data
    private void addDashboardData(Model model) {

        model.addAttribute("consumerCount", consumerRepository.count());
model.addAttribute("activeConsumerCount", consumerRepository.countByActiveTrue());
model.addAttribute("inactiveConsumerCount", consumerRepository.countByActiveFalse());
        model.addAttribute("billCount", billRepository.count());

        model.addAttribute(
                "paidBillCount",
                billRepository.countByPaymentStatusIgnoreCase("PAID"));

        model.addAttribute(
                "pendingBillCount",
                billRepository.countByPaymentStatusIgnoreCase("UNPAID"));

        model.addAttribute(
                "totalBilledAmount",
                billRepository.getTotalBilledAmount());

        model.addAttribute(
                "totalPaidAmount",
                billRepository.getAmountByPaymentStatus("PAID"));

        model.addAttribute(
                "totalPendingAmount",
                billRepository.getAmountByPaymentStatus("UNPAID"));

        model.addAttribute(
                "bills",
                billRepository.findAllByOrderByCreatedAtDesc());
    }

    // CSV field formatting
    private String csvEscape(String value) {

        if (value == null) {
            return "";
        }

        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
