
package com.restro.notification.service;

import com.restro.events.billing.BillPaidEvent;
import com.restro.events.billing.BillPaidItem;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class InvoicePdfServiceTest {

    private InvoicePdfService invoicePdfService;
    private BillPaidEvent event;

    @BeforeEach
    void setUp() {
        invoicePdfService = new InvoicePdfService();

        List<BillPaidItem> items = List.of(
                new BillPaidItem(
                        "Paneer Pizza",
                        2,
                        new BigDecimal("150.00"),
                        new BigDecimal("300.00")
                ),
                new BillPaidItem(
                        "Cold Coffee",
                        1,
                        new BigDecimal("80.00"),
                        new BigDecimal("80.00")
                )
        );

        event = new BillPaidEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "RST-20261231-TEST1234",
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Test Customer",
                "test@example.com",
                new BigDecimal("380.00"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new BigDecimal("380.00"),
                items,
                UUID.randomUUID(),
                new BigDecimal("380.00"),
                "UPI",
                "SUCCESS",
                Instant.now()
        );
    }

    @Test
    void shouldGenerateValidPdf() throws Exception {
        byte[] pdfBytes = invoicePdfService.generateInvoice(event);

        assertNotNull(pdfBytes);
        assertTrue(pdfBytes.length > 0);

        String signature = new String(
                pdfBytes, 0, 5,
                java.nio.charset.StandardCharsets.US_ASCII
        );

        assertEquals("%PDF-", signature);
    }

    @Test
    void shouldIncludeInvoiceDetailsInPdf() throws Exception {
        byte[] pdfBytes = invoicePdfService.generateInvoice(event);

        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            assertTrue(document.getNumberOfPages() > 0);

            String content = new org.apache.pdfbox.text.PDFTextStripper()
                    .getText(document);

            assertTrue(content.contains(event.billNumber()));
            assertTrue(content.contains(event.customerName()));
            assertTrue(content.contains(event.customerEmail()));
            assertTrue(content.contains("Paneer Pizza"));
            assertTrue(content.contains("Cold Coffee"));
            assertTrue(content.contains("UPI"));
            assertTrue(content.contains("SUCCESS"));
            assertTrue(content.contains("380.00"));
        }
    }

    @Test
    void shouldGeneratePdfWithMultipleItems() throws Exception {
        byte[] pdfBytes = invoicePdfService.generateInvoice(event);

        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            String content = new org.apache.pdfbox.text.PDFTextStripper()
                    .getText(document);

            assertTrue(content.contains("Paneer Pizza"));
            assertTrue(content.contains("Cold Coffee"));
        }
    }
}
