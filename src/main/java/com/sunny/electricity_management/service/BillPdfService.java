package com.sunny.electricity_management.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import com.sunny.electricity_management.model.ElectricityBill;
import com.sunny.electricity_management.repository.ElectricityBillRepository;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;

@Service
public class BillPdfService {

    private final ElectricityBillRepository billRepository;

    private static final Color NAVY = new Color(20, 48, 82);
    private static final Color BLUE = new Color(32, 112, 180);
    private static final Color TEAL = new Color(0, 145, 135);
    private static final Color LIGHT = new Color(239, 246, 251);
    private static final Color GREEN = new Color(28, 145, 85);
    private static final Color RED = new Color(190, 55, 55);
    private static final Color GREY = new Color(95, 105, 115);

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    public BillPdfService(ElectricityBillRepository billRepository) {
        this.billRepository = billRepository;
    }

    public byte[] generateBillPdf(Long billId) throws Exception {
        ElectricityBill bill = getBill(billId);

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 36, 36, 35, 35);

        PdfWriter.getInstance(document, output);
        document.open();

        addCompanyHeader(document, "ELECTRICITY BILL");

        PdfPTable meta = new PdfPTable(2);
        meta.setWidthPercentage(100);
        meta.setWidths(new float[]{1, 1});
        meta.setSpacingBefore(15);

        addCell(meta, "BILL NUMBER: " + bill.getId(), LIGHT, NAVY, true);
        addCell(meta, "BILL MONTH: " + safe(bill.getBillMonth()), LIGHT, NAVY, true);

        addSection(document, "01  CONSUMER INFORMATION");

        PdfPTable consumer = new PdfPTable(2);
        consumer.setWidthPercentage(100);
        consumer.setWidths(new float[]{1, 1});

        addCell(consumer, "Consumer Name\n" + bill.getConsumer().getName(),
                Color.WHITE, NAVY, false);
        addCell(consumer, "Meter Number\n" + bill.getConsumer().getMeterNumber(),
                Color.WHITE, NAVY, false);
        addCell(consumer, "Consumer Address\n" + bill.getConsumer().getAddress(),
                LIGHT, NAVY, false);
        addCell(consumer, "Billing Period\n" + safe(bill.getBillMonth()),
                LIGHT, NAVY, false);

        document.add(meta);
        document.add(consumer);

        addSection(document, "02  METER READING DETAILS");

        PdfPTable readings = new PdfPTable(3);
        readings.setWidthPercentage(100);
        readings.setWidths(new float[]{1, 1, 1});

        addCell(readings, "PREVIOUS READING", NAVY, Color.WHITE, true);
        addCell(readings, "CURRENT READING", NAVY, Color.WHITE, true);
        addCell(readings, "UNITS CONSUMED", TEAL, Color.WHITE, true);

        addCell(readings, String.valueOf(bill.getPreviousReading()),
                LIGHT, NAVY, true);
        addCell(readings, String.valueOf(bill.getCurrentReading()),
                LIGHT, NAVY, true);
        addCell(readings, String.valueOf(bill.getUnitsConsumed()),
                new Color(225, 246, 241), TEAL, true);

        document.add(readings);

        addSection(document, "03  BILLING SUMMARY");

        PdfPTable charges = new PdfPTable(2);
        charges.setWidthPercentage(100);
        charges.setWidths(new float[]{2, 1});

        addCell(charges, "Description", NAVY, Color.WHITE, true);
        addCell(charges, "Amount (INR)", NAVY, Color.WHITE, true);

        double units = bill.getUnitsConsumed();
        double first = Math.min(units, 100) * 3;
        double second = Math.min(Math.max(units - 100, 0), 100) * 5;
        double third = Math.max(units - 200, 0) * 7;

        addCell(charges, "First 100 Units @ Rs. 3", Color.WHITE, GREY, false);
        addCell(charges, money(first), Color.WHITE, NAVY, true);

        addCell(charges, "Next 100 Units @ Rs. 5", LIGHT, GREY, false);
        addCell(charges, money(second), LIGHT, NAVY, true);

        addCell(charges, "Above 200 Units @ Rs. 7", Color.WHITE, GREY, false);
        addCell(charges, money(third), Color.WHITE, NAVY, true);

        addCell(charges, "Fixed Charge", LIGHT, GREY, false);
        addCell(charges, money(50), LIGHT, NAVY, true);

        document.add(charges);

        PdfPTable total = new PdfPTable(2);
        total.setWidthPercentage(100);
        total.setSpacingBefore(8);
        total.setWidths(new float[]{2, 1});

        addCell(total, "TOTAL BILL AMOUNT", NAVY, Color.WHITE, true);
        addCell(total, "Rs. " + money(bill.getAmount()),
                TEAL, Color.WHITE, true);

        document.add(total);

        addSection(document, "04  PAYMENT INFORMATION");

        PdfPTable payment = new PdfPTable(2);
        payment.setWidthPercentage(100);

        boolean paid = "PAID".equalsIgnoreCase(bill.getPaymentStatus());
        Color statusColor = paid ? GREEN : RED;

        addCell(payment, "PAYMENT STATUS", LIGHT, NAVY, true);
        addCell(payment, safe(bill.getPaymentStatus()),
                statusColor, Color.WHITE, true);

        addCell(payment, "PAYMENT MODE",
                Color.WHITE, GREY, false);
        addCell(payment, safe(bill.getPaymentMode()),
                Color.WHITE, NAVY, false);

        addCell(payment, "PAYMENT DATE",
                LIGHT, GREY, false);
        addCell(payment, formatDate(bill),
                LIGHT, NAVY, false);

        addCell(payment, "TRANSACTION REFERENCE",
                Color.WHITE, GREY, false);
        addCell(payment, safe(bill.getTransactionReference()),
                Color.WHITE, NAVY, false);

        document.add(payment);

        addFooter(document, "This is a computer-generated demo electricity bill.");
        document.close();

        return output.toByteArray();
    }

    public byte[] generatePaymentReceiptPdf(Long billId) throws Exception {
        ElectricityBill bill = getBill(billId);

        if (!"PAID".equalsIgnoreCase(bill.getPaymentStatus())) {
            throw new IllegalArgumentException(
                    "Payment receipt is available only for paid bills.");
        }

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 36, 36, 35, 35);

        PdfWriter.getInstance(document, output);
        document.open();

        addCompanyHeader(document, "PAYMENT RECEIPT");

        addSection(document, "01  RECEIPT INFORMATION");

        PdfPTable info = new PdfPTable(2);
        info.setWidthPercentage(100);

        addCell(info, "Receipt Number\nREC-" + bill.getId(),
                LIGHT, NAVY, true);
        addCell(info, "Bill Month\n" + safe(bill.getBillMonth()),
                LIGHT, NAVY, true);

        document.add(info);

        addSection(document, "02  CONSUMER INFORMATION");

        PdfPTable consumer = new PdfPTable(2);
        consumer.setWidthPercentage(100);

        addCell(consumer, "Consumer\n" + bill.getConsumer().getName(),
                Color.WHITE, NAVY, false);
        addCell(consumer, "Meter Number\n" + bill.getConsumer().getMeterNumber(),
                Color.WHITE, NAVY, false);
        addCell(consumer, "Address\n" + bill.getConsumer().getAddress(),
                LIGHT, NAVY, false);
        addCell(consumer, "Payment Status\nPAID",
                new Color(225, 246, 231), GREEN, true);

        document.add(consumer);

        addSection(document, "03  PAYMENT DETAILS");

        PdfPTable details = new PdfPTable(2);
        details.setWidthPercentage(100);

        addCell(details, "Description", NAVY, Color.WHITE, true);
        addCell(details, "Details", NAVY, Color.WHITE, true);

        addCell(details, "Bill Amount", LIGHT, GREY, false);
        addCell(details, "Rs. " + money(bill.getAmount()), LIGHT, NAVY, true);

        addCell(details, "Payment Mode", Color.WHITE, GREY, false);
        addCell(details, safe(bill.getPaymentMode()), Color.WHITE, NAVY, false);

        addCell(details, "Payment Date & Time", LIGHT, GREY, false);
        addCell(details, formatDate(bill), LIGHT, NAVY, false);

        addCell(details, "Transaction Reference", Color.WHITE, GREY, false);
        addCell(details, safe(bill.getTransactionReference()),
                Color.WHITE, NAVY, false);

        document.add(details);

        PdfPTable total = new PdfPTable(1);
        total.setWidthPercentage(100);
        total.setSpacingBefore(15);

        addCell(total, "AMOUNT SUCCESSFULLY RECORDED: Rs. "
                + money(bill.getAmount()), TEAL, Color.WHITE, true);

        document.add(total);

        addFooter(document, "This is a computer-generated demo payment receipt.");
        document.close();

        return output.toByteArray();
    }

    private ElectricityBill getBill(Long billId) {
        return billRepository.findById(billId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Bill not found"));
    }

    private void addCompanyHeader(Document document, String subtitle)
            throws DocumentException {

        PdfPTable header = new PdfPTable(1);
        header.setWidthPercentage(100);

        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(NAVY);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPadding(20);

        Font companyFont = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD, 22, Color.WHITE);

        Font subtitleFont = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD, 12, new Color(120, 230, 215));

        Paragraph company = new Paragraph(
                "TATA POWER-DDL", companyFont);
        company.setAlignment(Element.ALIGN_CENTER);

        Paragraph sub = new Paragraph(subtitle, subtitleFont);
        sub.setAlignment(Element.ALIGN_CENTER);
        sub.setSpacingBefore(8);

        cell.addElement(company);
        cell.addElement(sub);
        header.addCell(cell);

        document.add(header);
    }

    private void addSection(Document document, String heading)
            throws DocumentException {

        Paragraph section = new Paragraph(
                heading,
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, BLUE));

        section.setSpacingBefore(15);
        section.setSpacingAfter(7);
        document.add(section);
    }

    private void addCell(PdfPTable table, String text,
                         Color background, Color foreground, boolean bold) {

        Font font = FontFactory.getFont(
                FontFactory.HELVETICA,
                9,
                bold ? Font.BOLD : Font.NORMAL,
                foreground);

        PdfPCell cell = new PdfPCell(new Phrase(
                text == null ? "-" : text, font));

        cell.setBackgroundColor(background);
        cell.setPadding(9);
        cell.setBorderColor(new Color(220, 228, 235));
        cell.setBorderWidth(0.6f);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        table.addCell(cell);
    }

    private void addFooter(Document document, String message)
            throws DocumentException {

        Paragraph footer = new Paragraph(
                message,
                FontFactory.getFont(FontFactory.HELVETICA, 8, GREY));

        footer.setAlignment(Element.ALIGN_CENTER);
        footer.setSpacingBefore(22);
        document.add(footer);

        Paragraph brand = new Paragraph(
                "TATA POWER-DDL | ACADEMIC DEMO",
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, TEAL));

        brand.setAlignment(Element.ALIGN_CENTER);
        brand.setSpacingBefore(5);
        document.add(brand);
    }

    private String money(double value) {
        return BigDecimal.valueOf(value)
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString();
    }

    private String safe(String value) {
        return value == null || value.isBlank()
                ? "Not recorded" : value;
    }

    private String formatDate(ElectricityBill bill) {
        return bill.getPaymentDate() == null
                ? "Not recorded"
                : bill.getPaymentDate().format(DATE_FORMAT);
    }
}