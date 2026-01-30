package com.example.inventory.web;

import java.security.Principal;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import com.example.inventory.service.InventoryService;
import com.example.inventory.service.InventoryService.BalanceView;
import com.example.inventory.service.InventoryService.TransactionView;
import com.example.inventory.domain.InventoryTransactionType;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

@Controller
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/inventory")
    public String list(Model model) {
        model.addAttribute("balances", inventoryService.listBalances());
        model.addAttribute("summaries", inventoryService.listProductSummaries());
        return "inventory";
    }

    @GetMapping("/inventory/tx")
    public String tx(Model model,
                     @RequestParam(required = false) String type,
                     @RequestParam(required = false) String sku,
                     @RequestParam(required = false) String location,
                     @RequestParam(required = false, name = "from") String fromDate,
                     @RequestParam(required = false, name = "to") String toDate) {
        InventoryTransactionType t = parseType(type);
        Instant fromTs = parseFrom(fromDate);
        Instant toTs = parseTo(toDate);
        List<TransactionView> rows = inventoryService.searchTransactions(t, sku, location, fromTs, toTs);
        model.addAttribute("rows", rows);
        model.addAttribute("type", type);
        model.addAttribute("sku", sku);
        model.addAttribute("location", location);
        model.addAttribute("from", fromDate);
        model.addAttribute("to", toDate);
        return "inventory_tx";
    }

    @GetMapping(value = "/inventory/tx/export.csv", produces = "text/csv")
    public ResponseEntity<byte[]> exportTxCsv(@RequestParam(required = false) String type,
                                              @RequestParam(required = false) String sku,
                                              @RequestParam(required = false) String location,
                                              @RequestParam(required = false, name = "from") String fromDate,
                                              @RequestParam(required = false, name = "to") String toDate) {
        InventoryTransactionType t = parseType(type);
        Instant fromTs = parseFrom(fromDate);
        Instant toTs = parseTo(toDate);
        List<TransactionView> rows = inventoryService.searchTransactions(t, sku, location, fromTs, toTs);
        StringBuilder sb = new StringBuilder();
        sb.append("createdAt,type,sku,name,location,lot,qty,actor\n");
        for (TransactionView r : rows) {
            sb.append(escape(r.createdAt())).append(',')
              .append(escape(r.type())).append(',')
              .append(escape(r.sku())).append(',')
              .append(escape(r.name())).append(',')
              .append(escape(r.location())).append(',')
              .append(escape(r.lot())).append(',')
              .append(Integer.toString(r.qty())).append(',')
              .append(escape(r.actor())).append('\n');
        }
        byte[] body = sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.TEXT_PLAIN);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=transactions.csv");
        return new ResponseEntity<>(body, headers, HttpStatus.OK);
    }

    @GetMapping(value = "/inventory/export.csv", produces = "text/csv")
    public ResponseEntity<byte[]> exportCsv() {
        List<BalanceView> rows = inventoryService.listBalances();
        StringBuilder sb = new StringBuilder();
        sb.append("sku,name,location,lot,onHand\n");
        for (BalanceView b : rows) {
            sb.append(escape(b.sku())).append(',')
              .append(escape(b.name())).append(',')
              .append(escape(b.locationCode())).append(',')
              .append(escape(b.lotNo())).append(',')
              .append(Integer.toString(b.onHand())).append('\n');
        }
        byte[] body = sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.TEXT_PLAIN);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=inventory.csv");
        return new ResponseEntity<>(body, headers, HttpStatus.OK);
    }

    @GetMapping(value = "/inventory/export.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> exportPdf() throws IOException {
        List<BalanceView> rows = inventoryService.listBalances();
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(PDRectangle.LETTER);
            doc.addPage(page);
            PDPageContentStream cs = new PDPageContentStream(doc, page);
            float margin = 50;
            float y = page.getMediaBox().getHeight() - margin;
            cs.setFont(PDType1Font.HELVETICA_BOLD, 14);
            cs.beginText();
            cs.newLineAtOffset(margin, y);
            cs.showText("Current Stock Report");
            cs.endText();
            y -= 24;
            cs.setFont(PDType1Font.HELVETICA, 10);
            // header
            cs.beginText();
            cs.newLineAtOffset(margin, y);
            cs.showText("SKU | Name | Location | Lot | OnHand");
            cs.endText();
            y -= 16;

            AtomicInteger count = new AtomicInteger();
            for (BalanceView b : rows) {
                if (y < margin + 40) {
                    cs.close();
                    page = new PDPage(PDRectangle.LETTER);
                    doc.addPage(page);
                    cs = new PDPageContentStream(doc, page);
                    y = page.getMediaBox().getHeight() - margin;
                    cs.setFont(PDType1Font.HELVETICA, 10);
                }
                cs.beginText();
                cs.newLineAtOffset(margin, y);
                String line = String.format("%s | %s | %s | %s | %d", b.sku(), b.name(), b.locationCode(), b.lotNo(), b.onHand());
                cs.showText(line);
                cs.endText();
                y -= 14;
                count.incrementAndGet();
            }
            cs.close();
            doc.save(baos);
            HttpHeaders headers = new HttpHeaders();
            headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=inventory.pdf");
            return new ResponseEntity<>(baos.toByteArray(), headers, HttpStatus.OK);
        }
    }

    private static String escape(String v) {
        if (v == null) return "";
        boolean needsQuote = v.contains(",") || v.contains("\"") || v.contains("\n");
        String s = v.replace("\"", "\"\"");
        return needsQuote ? ("\"" + s + "\"") : s;
    }

    private InventoryTransactionType parseType(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.isEmpty()) return null;
        try {
            return InventoryTransactionType.valueOf(t.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private Instant parseFrom(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.isEmpty()) return null;
        LocalDate d = LocalDate.parse(t);
        return d.atStartOfDay(ZoneId.systemDefault()).toInstant();
        
    }

    private Instant parseTo(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.isEmpty()) return null;
        LocalDate d = LocalDate.parse(t);
        return d.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().minusSeconds(1);
    }

    @PostMapping("/inventory/receive")
    public String receive(@RequestParam String sku,
                          @RequestParam String location,
                          @RequestParam String lot,
                          @RequestParam int qty,
                          Principal principal,
                          RedirectAttributes ra) {
        try {
            String actor = principal != null ? principal.getName() : "system";
            inventoryService.receive(sku.trim(), location.trim(), lot.trim(), qty, actor);
            ra.addAttribute("ok", "Received");
        } catch (Exception e) {
            ra.addAttribute("error", e.getMessage());
        }
        return "redirect:/inventory";
    }

    @PostMapping("/inventory/ship")
    public String ship(@RequestParam String sku,
                       @RequestParam String location,
                       @RequestParam int qty,
                       Principal principal,
                       RedirectAttributes ra) {
        try {
            String actor = principal != null ? principal.getName() : "system";
            inventoryService.ship(sku.trim(), location.trim(), qty, actor);
            ra.addAttribute("ok", "Shipped");
        } catch (Exception e) {
            ra.addAttribute("error", e.getMessage());
        }
        return "redirect:/inventory";
    }

    @PostMapping("/inventory/adjust")
    public String adjust(@RequestParam String sku,
                         @RequestParam String location,
                         @RequestParam String lot,
                         @RequestParam int delta,
                         Principal principal,
                         RedirectAttributes ra) {
        try {
            String actor = principal != null ? principal.getName() : "system";
            inventoryService.adjust(sku.trim(), location.trim(), lot.trim(), delta, actor);
            ra.addAttribute("ok", "Adjusted");
        } catch (Exception e) {
            ra.addAttribute("error", e.getMessage());
        }
        return "redirect:/inventory";
    }
}
