
package com.restro.notification.service;

import com.restro.events.billing.BillPaidEvent;
import com.restro.events.billing.BillPaidItem;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Service
@Slf4j
public class InvoicePdfService {

    private static final float PAGE_WIDTH = 595;
    private static final float LEFT = 45;
    private static final float RIGHT = 550;

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a")
                    .withZone(ZoneId.of("Asia/Kolkata"));

    private final PDType1Font regularFont =
            new PDType1Font(Standard14Fonts.FontName.HELVETICA);

    private final PDType1Font boldFont =
            new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    public byte[] generateInvoice(BillPaidEvent event) throws IOException {

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            PDPage page = new PDPage();
            document.addPage(page);

            PDPageContentStream content =
                    new PDPageContentStream(document, page);

            float y = 750;

            // Restaurant heading
            writeText(content, boldFont, 25, LEFT, y, "RESTRO");
            y -= 25;

            writeText(content, regularFont, 10, LEFT, y,
                    "RESTAURANT MANAGEMENT SYSTEM");
            y -= 35;

            writeText(content, boldFont, 17, LEFT, y,
                    "TAX INVOICE / PAYMENT RECEIPT");
            y -= 35;

            // Bill details
            writeText(content, boldFont, 12, LEFT, y, "BILL DETAILS");
            y -= 22;

            writeText(content, regularFont, 10, LEFT, y,
                    "Bill Number: " + event.billNumber());
            y -= 17;

            writeText(content, regularFont, 10, LEFT, y,
                    "Bill ID: " + event.billId());
            y -= 17;

            writeText(content, regularFont, 10, LEFT, y,
                    "Payment Date & Time: " + DATE_FORMAT.format(event.paidAt()));
            y -= 30;

            // Customer details
            writeText(content, boldFont, 12, LEFT, y, "CUSTOMER DETAILS");
            y -= 22;

            writeText(content, regularFont, 10, LEFT, y,
                    "Customer Name: " + safe(event.customerName()));
            y -= 17;

            writeText(content, regularFont, 10, LEFT, y,
                    "Customer Email: " + safe(event.customerEmail()));
            y -= 30;

            // Ordered items
            writeText(content, boldFont, 12, LEFT, y, "ORDERED ITEMS");
            y -= 25;

            writeText(content, boldFont, 9, LEFT, y, "Menu Item");
            writeText(content, boldFont, 9, 320, y, "Qty");
            writeText(content, boldFont, 9, 370, y, "Unit Price");
            writeText(content, boldFont, 9, 470, y, "Total");

            y -= 12;
            drawLine(content, y);
            y -= 18;

            for (BillPaidItem item : event.items()) {

                if (y < 100) {
                    content.close();

                    page = new PDPage();
                    document.addPage(page);
                    content = new PDPageContentStream(document, page);

                    y = 750;

                    writeText(content, boldFont, 14, LEFT, y,
                            "RESTRO - INVOICE CONTINUED");
                    y -= 35;

                    writeText(content, boldFont, 9, LEFT, y, "Menu Item");
                    writeText(content, boldFont, 9, 320, y, "Qty");
                    writeText(content, boldFont, 9, 370, y, "Unit Price");
                    writeText(content, boldFont, 9, 470, y, "Total");

                    y -= 12;
                    drawLine(content, y);
                    y -= 18;
                }

                writeText(content, regularFont, 9, LEFT, y,
                        safe(item.itemName()));

                writeText(content, regularFont, 9, 320, y,
                        String.valueOf(item.quantity()));

                writeText(content, regularFont, 9, 370, y,
                        "INR " + item.unitPrice());

                writeText(content, regularFont, 9, 470, y,
                        "INR " + item.lineTotal());

                y -= 22;
            }

            y -= 10;
            drawLine(content, y);
            y -= 25;

            // Financial summary
            writeText(content, boldFont, 12, LEFT, y,
                    "PAYMENT SUMMARY");
            y -= 25;

            writeAmount(content, y, "Subtotal", event.subtotal());
            y -= 20;

            writeAmount(content, y, "Tax", event.taxAmount());
            y -= 20;

            writeAmount(content, y, "Discount", event.discountAmount());
            y -= 25;

            drawLine(content, y);
            y -= 25;

            writeAmount(content, boldFont, 13, y,
                    "GRAND TOTAL", event.grandTotal());

            y -= 40;

            // Payment details
            writeText(content, boldFont, 12, LEFT, y,
                    "PAYMENT INFORMATION");
            y -= 22;

            writeText(content, regularFont, 10, LEFT, y,
                    "Payment Method: " + safe(event.paymentMethod()));
            y -= 18;

            writeText(content, regularFont, 10, LEFT, y,
                    "Payment Status: " + safe(event.paymentStatus()));
            y -= 18;

            writeText(content, regularFont, 10, LEFT, y,
                    "Final Transaction Amount: INR " + event.paymentAmount());
            y -= 18;

            writeText(content, regularFont, 10, LEFT, y,
                    "Payment ID: " + event.paymentId());

            y -= 45;

            writeText(content, boldFont, 11, LEFT, y,
                    "Thank you for dining with Restro!");

            y -= 18;

            writeText(content, regularFont, 9, LEFT, y,
                    "This is a computer-generated invoice.");

            content.close();

            document.save(output);

            log.info("Detailed invoice generated for bill: {}",
                    event.billNumber());

            return output.toByteArray();
        }
    }

    private void writeText(
            PDPageContentStream content,
            PDType1Font font,
            float size,
            float x,
            float y,
            String text
    ) throws IOException {

        content.beginText();
        content.setFont(font, size);
        content.newLineAtOffset(x, y);
        content.showText(safe(text));
        content.endText();
    }

    private void writeAmount(
            PDPageContentStream content,
            float y,
            String label,
            java.math.BigDecimal amount
    ) throws IOException {

        writeAmount(content, regularFont, 10, y, label, amount);
    }

    private void writeAmount(
            PDPageContentStream content,
            PDType1Font font,
            float size,
            float y,
            String label,
            java.math.BigDecimal amount
    ) throws IOException {

        writeText(content, font, size, LEFT, y, label);
        writeText(content, font, size, 430, y, "INR " + amount);
    }

    private void drawLine(
            PDPageContentStream content,
            float y
    ) throws IOException {

        content.moveTo(LEFT, y);
        content.lineTo(RIGHT, y);
        content.stroke();
    }

    private String safe(String value) {
        return value == null ? "N/A" : value;
    }
}
