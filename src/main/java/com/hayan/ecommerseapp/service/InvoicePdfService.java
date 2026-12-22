package com.hayan.ecommerseapp.service;

import com.hayan.ecommerseapp.entity.Invoice;
import com.hayan.ecommerseapp.entity.Order;
import com.hayan.ecommerseapp.entity.OrderItem;
import com.hayan.ecommerseapp.exception.ResourceNotFoundException;
import com.hayan.ecommerseapp.repository.InvoiceRepository;
import lombok.RequiredArgsConstructor;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
public class InvoicePdfService {

    private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
    private static final Font BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
    private static final Font NORMAL = FontFactory.getFont(FontFactory.HELVETICA, 10);
    private static final Font SMALL = FontFactory.getFont(FontFactory.HELVETICA, 8);

    private final InvoiceRepository invoiceRepository;

    // readOnly transaction: the order's items are loaded lazily, so a session must be open.
    // The PDF is built in memory and handed back as bytes. It is never saved to disk.
    @Transactional(readOnly = true)
    public byte[] generatePdf(Long orderId) {
        Invoice invoice = invoiceRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        Order order = invoice.getOrder();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 40, 40, 40, 40);

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Paragraph title = new Paragraph("TAX INVOICE", TITLE);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(16);
            document.add(title);

            // Seller on the left, invoice details on the right.
            PdfPTable top = new PdfPTable(2);
            top.setWidthPercentage(100);
            top.addCell(block("Sold by",
                    invoice.getSellerName(),
                    invoice.getSellerAddress(),
                    invoice.getSellerGstin() == null ? "GSTIN: not provided" : "GSTIN: " + invoice.getSellerGstin()));
            top.addCell(block("Invoice details",
                    "Invoice no: " + invoice.getInvoiceNumber(),
                    "Invoice date: " + invoice.getInvoiceDate(),
                    "Order no: " + order.getId(),
                    "Payment: Online"));
            document.add(top);

            PdfPTable bill = new PdfPTable(1);
            bill.setWidthPercentage(100);
            bill.addCell(block("Billed to", invoice.getBuyerName(), invoice.getBillingAddress()));
            document.add(bill);

            // Items table: one row per order line.
            PdfPTable items = new PdfPTable(new float[]{5f, 1.2f, 2.2f, 2.2f});
            items.setWidthPercentage(100);
            items.setSpacingBefore(8);
            items.addCell(headerCell("Item", Element.ALIGN_LEFT));
            items.addCell(headerCell("Qty", Element.ALIGN_CENTER));
            items.addCell(headerCell("Price (incl. GST)", Element.ALIGN_RIGHT));
            items.addCell(headerCell("Amount", Element.ALIGN_RIGHT));

            // DSA moment: a simple loop over the order's lines, one table row each.
            for (OrderItem item : order.getItems()) {
                BigDecimal lineTotal = item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
                items.addCell(cell(item.getProductName(), NORMAL, Element.ALIGN_LEFT));
                items.addCell(cell(String.valueOf(item.getQuantity()), NORMAL, Element.ALIGN_CENTER));
                items.addCell(cell(money(item.getPrice()), NORMAL, Element.ALIGN_RIGHT));
                items.addCell(cell(money(lineTotal), NORMAL, Element.ALIGN_RIGHT));
            }
            document.add(items);

            // Totals come from the stored Invoice row, not recalculated here.
            PdfPTable totals = new PdfPTable(new float[]{7f, 3f});
            totals.setWidthPercentage(100);
            totals.setSpacingBefore(8);
            addTotalRow(totals, "Taxable value", money(invoice.getTaxableAmount()), false);
            addTotalRow(totals, "GST @ " + invoice.getGstRate().stripTrailingZeros().toPlainString() + "%",
                    money(invoice.getGstAmount()), false);
            addTotalRow(totals, "Total (incl. GST)", money(invoice.getTotalAmount()), true);
            document.add(totals);

            Paragraph note = new Paragraph(
                    "Prices include GST. This is a computer-generated invoice and needs no signature.", SMALL);
            note.setSpacingBefore(24);
            document.add(note);

            document.close();
        } catch (Exception e) {
            throw new IllegalStateException("Could not build the invoice PDF", e);
        }

        return out.toByteArray();
    }

    // A borderless block: a bold heading and a few lines of text.
    private PdfPCell block(String heading, String... lines) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPaddingBottom(12);
        cell.addElement(new Paragraph(heading, BOLD));
        for (String line : lines) {
            cell.addElement(new Paragraph(line, NORMAL));
        }
        return cell;
    }

    private PdfPCell headerCell(String text, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, BOLD));
        cell.setHorizontalAlignment(alignment);
        cell.setBackgroundColor(Color.LIGHT_GRAY);
        cell.setPadding(5);
        return cell;
    }

    private PdfPCell cell(String text, Font font, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(alignment);
        cell.setPadding(5);
        return cell;
    }

    private void addTotalRow(PdfPTable table, String label, String value, boolean bold) {
        Font font = bold ? BOLD : NORMAL;
        PdfPCell labelCell = new PdfPCell(new Phrase(label, font));
        labelCell.setBorder(Rectangle.NO_BORDER);
        labelCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        PdfPCell valueCell = new PdfPCell(new Phrase(value, font));
        valueCell.setBorder(Rectangle.NO_BORDER);
        valueCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.addCell(labelCell);
        table.addCell(valueCell);
    }

    // "Rs." and not the rupee sign: the built-in PDF fonts can't draw the symbol.
    private String money(BigDecimal amount) {
        return "Rs. " + amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}