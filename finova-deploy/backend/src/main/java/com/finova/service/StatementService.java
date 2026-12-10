package com.finova.service;

import com.finova.dto.Responses.AccountDto;
import com.finova.dto.Responses.TransactionDto;
import com.finova.exception.BusinessException;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StatementService {
    public record StatementFile(byte[] bytes, String filename, String contentType) {}

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private final TransactionService transactionService;
    private final CustomerService customerService;

    public StatementFile generate(Long userId, LocalDate from, LocalDate to, String format) {
        if (from != null && to != null && from.isAfter(to)) throw BusinessException.badRequest("'From' date must not be after 'To' date");
        AccountDto account = customerService.account(userId);
        List<TransactionDto> rows = transactionService.statementRows(userId, from, to);
        String base = "finova-statement-" + account.accountNumber();
        if ("pdf".equalsIgnoreCase(format)) return new StatementFile(pdf(account, rows, from, to), base + ".pdf", "application/pdf");
        if ("csv".equalsIgnoreCase(format)) return new StatementFile(csv(account, rows), base + ".csv", "text/csv");
        throw BusinessException.badRequest("Format must be 'pdf' or 'csv'");
    }

    private static boolean isCredit(TransactionDto t) {
        return switch (t.type()) { case DEPOSIT, TRANSFER_RECEIVED -> true; default -> false; };
    }

    private static String counterparty(TransactionDto t) {
        return switch (t.type()) {
            case TRANSFER_SENT -> t.receiverAccount();
            case TRANSFER_RECEIVED -> t.senderAccount();
            default -> "Bank";
        };
    }

    private byte[] csv(AccountDto acc, List<TransactionDto> rows) {
        StringBuilder sb = new StringBuilder("Date,Reference,Type,Counterparty,Description,Credit,Debit,Status\n");
        for (TransactionDto t : rows) {
            sb.append(t.createdAt().format(DT)).append(',').append(t.reference()).append(',').append(t.type()).append(',')
                    .append(counterparty(t)).append(',').append(escape(t.description())).append(',')
                    .append(isCredit(t) ? t.amount().toPlainString() : "").append(',')
                    .append(isCredit(t) ? "" : t.amount().toPlainString()).append(',').append(t.status()).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String escape(String v) {
        if (v == null) return "";
        String s = v.replace("\"", "\"\"");
        // Prevent spreadsheet formula injection
        if (!s.isEmpty() && "=+-@".indexOf(s.charAt(0)) >= 0) s = "'" + s;
        return "\"" + s + "\"";
    }

    private byte[] pdf(AccountDto acc, List<TransactionDto> rows, LocalDate from, LocalDate to) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();
            Font h1 = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
            Font normal = FontFactory.getFont(FontFactory.HELVETICA, 10);
            Font small = FontFactory.getFont(FontFactory.HELVETICA, 8);
            Font bold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8);
            doc.add(new Paragraph("FINOVA - Account Statement", h1));
            doc.add(new Paragraph("Account Holder: " + acc.holderName(), normal));
            doc.add(new Paragraph("Account Number: " + acc.accountNumber(), normal));
            doc.add(new Paragraph("Period: " + (from == null ? "Beginning" : from) + " to " + (to == null ? "Today" : to), normal));
            doc.add(new Paragraph("Current Balance: INR " + String.format("%,.2f", acc.balance()), normal));
            doc.add(new Paragraph(" "));
            PdfPTable table = new PdfPTable(new float[]{2.2f, 3f, 2.2f, 2.4f, 2f, 2f});
            table.setWidthPercentage(100);
            for (String h : new String[]{"Date", "Reference", "Type", "Counterparty", "Credit (INR)", "Debit (INR)"}) {
                PdfPCell c = new PdfPCell(new Phrase(h, bold));
                c.setBackgroundColor(new java.awt.Color(225, 232, 245));
                table.addCell(c);
            }
            BigDecimal credit = BigDecimal.ZERO, debit = BigDecimal.ZERO;
            for (TransactionDto t : rows) {
                table.addCell(new Phrase(t.createdAt().format(DT), small));
                table.addCell(new Phrase(t.reference(), small));
                table.addCell(new Phrase(t.type().name(), small));
                table.addCell(new Phrase(counterparty(t), small));
                String c = isCredit(t) ? String.format("%,.2f", t.amount()) : "";
                String d = isCredit(t) ? "" : String.format("%,.2f", t.amount());
                PdfPCell cc = new PdfPCell(new Phrase(c, small)); cc.setHorizontalAlignment(Element.ALIGN_RIGHT); table.addCell(cc);
                PdfPCell dc = new PdfPCell(new Phrase(d, small)); dc.setHorizontalAlignment(Element.ALIGN_RIGHT); table.addCell(dc);
                if (isCredit(t)) credit = credit.add(t.amount()); else debit = debit.add(t.amount());
            }
            doc.add(table);
            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("Total credits: INR " + String.format("%,.2f", credit) + "    Total debits: INR " + String.format("%,.2f", debit)
                    + "    Transactions: " + rows.size(), normal));
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Could not generate PDF statement", e);
        }
    }
}
