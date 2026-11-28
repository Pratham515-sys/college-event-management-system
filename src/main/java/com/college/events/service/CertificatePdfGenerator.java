package com.college.events.service;

import com.college.events.model.Certificate;
import com.college.events.model.Event;
import com.college.events.model.User;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

/** Renders a participation certificate as a landscape A4 PDF. */
@Component
public class CertificatePdfGenerator {

    private static final Color NAVY = new Color(30, 41, 99);
    private static final Color GOLD = new Color(184, 134, 11);
    private static final Color GREY = new Color(90, 90, 90);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMMM yyyy");

    public byte[] generate(Certificate certificate) {
        Event event = certificate.getEventRegistration().getEvent();
        User student = certificate.getEventRegistration().getStudent();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4.rotate(), 60, 60, 50, 40);
        PdfWriter writer = PdfWriter.getInstance(doc, out);
        doc.addTitle("Certificate " + certificate.getCertificateNumber());
        doc.addAuthor("College Event Management System");
        doc.open();

        drawBorder(writer.getDirectContent(), doc.getPageSize());

        add(doc, "COLLEGE EVENT MANAGEMENT SYSTEM", font(Font.BOLD, 13, GREY), 10, 0);
        add(doc, "Certificate of Participation", font(Font.BOLD, 34, NAVY), 26, 6);
        add(doc, "This is to certify that", font(Font.ITALIC, 15, GREY), 6, 0);
        add(doc, student.getName(), font(Font.BOLD, 30, GOLD), 4, 0);
        if (student.getDepartment() != null && !student.getDepartment().isBlank())
            add(doc, "Department of " + student.getDepartment(), font(Font.NORMAL, 13, GREY), 8, 0);
        add(doc, "has successfully participated in", font(Font.ITALIC, 15, GREY), 6, 8);
        add(doc, event.getTitle(), font(Font.BOLD, 22, NAVY), 4, 0);
        add(doc, event.getCategory().getName() + " event held on " + event.getEventDate().format(DATE)
                + " at " + event.getVenue(), font(Font.NORMAL, 13, GREY), 40, 0);

        // Signature row
        PdfContentByte cb = writer.getDirectContent();
        float y = 120;
        float left = doc.left() + 60, right = doc.right() - 260;
        cb.setColorStroke(GREY);
        cb.setLineWidth(0.8f);
        cb.moveTo(left, y); cb.lineTo(left + 200, y);
        cb.moveTo(right, y); cb.lineTo(right + 200, y);
        cb.stroke();
        text(cb, event.getOrganizer().getName(), left + 100, y - 16, 12, Font.BOLD);
        text(cb, "Event Coordinator", left + 100, y - 30, 10, Font.NORMAL);
        text(cb, certificate.getIssueDate().format(DATE), right + 100, y - 16, 12, Font.BOLD);
        text(cb, "Date of Issue", right + 100, y - 30, 10, Font.NORMAL);

        text(cb, "Certificate No: " + certificate.getCertificateNumber()
                        + "   |   Verify this certificate on the College Events portal (Verify Certificate page)",
                doc.getPageSize().getWidth() / 2, 48, 9, Font.NORMAL);

        doc.close();
        return out.toByteArray();
    }

    private void drawBorder(PdfContentByte cb, Rectangle page) {
        cb.setColorStroke(NAVY);
        cb.setLineWidth(6);
        cb.rectangle(20, 20, page.getWidth() - 40, page.getHeight() - 40);
        cb.stroke();
        cb.setColorStroke(GOLD);
        cb.setLineWidth(1.5f);
        cb.rectangle(32, 32, page.getWidth() - 64, page.getHeight() - 64);
        cb.stroke();
    }

    private void add(Document doc, String text, Font font, float spacingAfter, float spacingBefore) {
        Paragraph p = new Paragraph(text, font);
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingAfter(spacingAfter);
        p.setSpacingBefore(spacingBefore);
        doc.add(p);
    }

    private void text(PdfContentByte cb, String text, float x, float y, float size, int style) {
        Phrase phrase = new Phrase(text, font(style, size, GREY));
        com.lowagie.text.pdf.ColumnText.showTextAligned(cb, Element.ALIGN_CENTER, phrase, x, y, 0);
    }

    private Font font(int style, float size, Color color) {
        return FontFactory.getFont(FontFactory.HELVETICA, size, style, color);
    }
}
