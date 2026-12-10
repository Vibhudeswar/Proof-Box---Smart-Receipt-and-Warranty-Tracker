package com.proofbox;

import com.proofbox.dto.ReceiptClassificationDtos.ClassificationResponse;
import com.proofbox.service.ReceiptClassificationService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ReceiptClassificationServiceTest {

    private final ReceiptClassificationService classifier = new ReceiptClassificationService();

    @Test
    void classifiesLaptopInvoiceWithYearsWarrantyAndRupeeTotal() {
        String receiptText = """
            CROMA ELECTRONICS TAX INVOICE
            Invoice No: INV-2026-9912
            Invoice Date: 14/08/2026
            Item Description: Dell XPS 15 9530 Laptop OLED 16GB
            Qty: 1
            Warranty: 2 Years Onsite Warranty
            Subtotal: ₹1,23,720.34
            GST 18%: ₹22,269.66
            Grand Total: ₹1,45,990.00
            """;

        ClassificationResponse result = classifier.classify(receiptText, "croma_invoice.pdf");

        assertEquals("Dell", result.brand());
        assertEquals("Computers & Laptops", result.category());
        assertTrue(result.productName().contains("Dell XPS 15"));
        assertEquals(LocalDate.of(2026, 8, 14), result.purchaseDate());
        assertEquals(24, result.warrantyMonths());
        assertEquals(new BigDecimal("145990.00"), result.purchasePrice());
        assertEquals("HIGH", result.confidence());
    }

    @Test
    void classifiesHomeApplianceReceiptWithMonthsWarranty() {
        String receiptText = """
            RELIANCE DIGITAL
            Order Date: 2026-11-01
            LG 322L Frost Free Double Door Refrigerator
            24 Months Manufacturer Warranty
            Total Amount: Rs. 34,500.00
            """;

        ClassificationResponse result = classifier.classify(receiptText, "lg_fridge.jpg");

        assertEquals("LG", result.brand());
        assertEquals("Home Appliances", result.category());
        assertTrue(result.productName().contains("LG 322L"));
        assertEquals(LocalDate.of(2026, 11, 1), result.purchaseDate());
        assertEquals(24, result.warrantyMonths());
        assertEquals(new BigDecimal("34500.00"), result.purchasePrice());
    }

    @Test
    void classifiesMobileReceiptWithDollarAmountAndDefaultWarranty() {
        String receiptText = """
            Apple Store Online Receipt
            Purchase Date: Dec 02, 2026
            Apple iPhone 16 Pro 256GB Titanium
            Total: $1,099.00
            """;

        ClassificationResponse result = classifier.classify(receiptText, "receipt.png");

        assertEquals("Apple", result.brand());
        assertEquals("Mobile & Tablets", result.category());
        assertTrue(result.productName().contains("iPhone 16 Pro"));
        assertEquals(LocalDate.of(2026, 12, 2), result.purchaseDate());
        assertEquals(12, result.warrantyMonths());
        assertEquals(new BigDecimal("1099.00"), result.purchasePrice());
    }

    @Test
    void classifiesAudioReceiptWithSixMonthsWarranty() {
        String receiptText = """
            Amazon.in Tax Invoice
            Date: 05-10-2026
            Sony WH-1000XM5 Wireless Noise Cancelling Headphones
            6 months warranty
            Net Payable: ₹26,990.00
            """;

        ClassificationResponse result = classifier.classify(receiptText, "sony.pdf");

        assertEquals("Sony", result.brand());
        assertEquals("Audio & Accessories", result.category());
        assertTrue(result.productName().contains("WH-1000XM5"));
        assertEquals(LocalDate.of(2026, 10, 5), result.purchaseDate());
        assertEquals(6, result.warrantyMonths());
        assertEquals(new BigDecimal("26990.00"), result.purchasePrice());
    }
}
