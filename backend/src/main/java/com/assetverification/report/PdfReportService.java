package com.assetverification.report;

import com.assetverification.cycle.CycleService;
import com.assetverification.cycle.VerificationCycle;
import com.assetverification.inventory.InventoryItem;
import com.assetverification.inventory.InventoryRepository;
import com.assetverification.verification.VerificationTask;
import com.assetverification.verification.VerificationRepository;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.signatures.PdfSigner;
import com.itextpdf.signatures.IExternalSignature;
import com.itextpdf.signatures.PrivateKeySignature;
import com.itextpdf.signatures.BouncyCastleDigest;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.StampingProperties;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.URL;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.util.List;

@Service
public class PdfReportService {

        private final CycleService cycleService;
        private final VerificationRepository verificationRepository;
        private final InventoryRepository inventoryRepository;

        public PdfReportService(CycleService cycleService, VerificationRepository verificationRepository,
                        InventoryRepository inventoryRepository) {
                this.cycleService = cycleService;
                this.verificationRepository = verificationRepository;
                this.inventoryRepository = inventoryRepository;
        }

        public byte[] generateReport(Long cycleId) throws Exception {
                VerificationCycle cycle = cycleService.getCycleById(cycleId);
                List<VerificationTask> tasks = verificationRepository.findByCycleId(cycleId);

                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                PdfWriter writer = new PdfWriter(baos);
                PdfDocument pdf = new PdfDocument(writer);
                Document document = new Document(pdf);

                PdfFont bold = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
                PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);
                PdfFont italic = PdfFontFactory.createFont(StandardFonts.HELVETICA_OBLIQUE);

                // === HEADER ===
                document.add(new Paragraph("INDIAN INSTITUTE OF TECHNOLOGY DHARWAD")
                                .setFont(bold).setFontSize(14).setTextAlignment(TextAlignment.CENTER));
                document.add(new Paragraph("CHIKKAMALLIGAWAD, DHARWAD - 580 011, KARNATAKA")
                                .setFont(regular).setFontSize(9).setTextAlignment(TextAlignment.CENTER));
                document.add(new Paragraph("MATERIALS MANAGEMENT DIVISION (MMD) | email: mmd.office@iitdh.ac.in")
                                .setFont(italic).setFontSize(9).setTextAlignment(TextAlignment.CENTER));
                document.add(new Paragraph("\n"));

                // === TITLE ===
                document.add(new Paragraph("ASSET VERIFICATION REPORT BY THE DEPARTMENT")
                                .setFont(bold).setFontSize(13).setTextAlignment(TextAlignment.CENTER).setUnderline());
                document.add(new Paragraph("(for FY " + cycle.getFinancialYear() + ")")
                                .setFont(regular).setFontSize(10).setTextAlignment(TextAlignment.CENTER));
                document.add(new Paragraph("\n"));

                // === DEPARTMENT ===
                document.add(new Paragraph("Department: " + safe(cycle.getDepartment()))
                                .setFont(bold).setFontSize(11));
                document.add(new Paragraph("\n"));

                // === SUMMARY TABLE ===
                long totalAssets = tasks.size();
                long verified = tasks.stream().filter(VerificationTask::isSubmitted).count();
                long discrepancies = tasks.stream()
                                .filter(t -> t.getStatus() != null && t
                                                .getStatus() != com.assetverification.inventory.InventoryItem.ItemStatus.AVAILABLE)
                                .count();

                document.add(new Paragraph(
                                "The detailed list of assets and their verification status is attached herewith as an Annexure. The summary of which is as below:")
                                .setFont(regular).setFontSize(10));

                Table summaryTable = new Table(UnitValue.createPercentArray(new float[] { 1, 1, 1 }))
                                .setWidth(UnitValue.createPercentValue(80)).setMarginTop(10);
                summaryTable.addHeaderCell(new Cell()
                                .add(new Paragraph("Total Assets as per Record").setFont(italic).setFontSize(9)));
                summaryTable.addHeaderCell(new Cell()
                                .add(new Paragraph("Total Assets Physically Verified").setFont(italic).setFontSize(9)));
                summaryTable.addHeaderCell(
                                new Cell().add(new Paragraph("Discrepancies (if any)").setFont(italic).setFontSize(9)));
                summaryTable.addCell(new Cell()
                                .add(new Paragraph(String.valueOf(totalAssets)).setFont(regular).setFontSize(10)));
                summaryTable.addCell(new Cell()
                                .add(new Paragraph(String.valueOf(verified)).setFont(regular).setFontSize(10)));
                summaryTable.addCell(new Cell()
                                .add(new Paragraph(String.valueOf(discrepancies)).setFont(regular).setFontSize(10)));
                document.add(summaryTable);
                document.add(new Paragraph("\n"));

                // === VERIFICATION DETAILS TABLE ===
                document.add(new Paragraph(
                                "PHYSICAL ASSET VERIFICATION OF THE FINANCIAL YEAR " + cycle.getFinancialYear())
                                .setFont(bold).setFontSize(11).setTextAlignment(TextAlignment.CENTER));
                document.add(new Paragraph(safe(cycle.getDepartment()).toUpperCase())
                                .setFont(bold).setFontSize(10).setTextAlignment(TextAlignment.CENTER));

                Table detailTable = new Table(
                                UnitValue.createPercentArray(new float[] { 0.5f, 1.5f, 1.5f, 0.5f, 1, 1, 1, 1 }))
                                .setWidth(UnitValue.createPercentValue(100)).setFontSize(7).setMarginTop(10);

                String[] headers = { "Sl.", "Asset Tag", "Asset Name", "Qty", "Supplier", "Location", "Status",
                                "Remarks" };
                for (String h : headers) {
                        detailTable.addHeaderCell(new Cell().add(new Paragraph(h).setFont(bold)));
                }

                int sl = 1;
                for (VerificationTask task : tasks) {
                        InventoryItem item = inventoryRepository.findById(task.getInventoryItemId()).orElse(null);
                        if (item == null)
                                continue;
                        detailTable.addCell(new Cell().add(new Paragraph(String.valueOf(sl++))));
                        detailTable.addCell(new Cell().add(new Paragraph(safe(item.getAssetTagNumber()))));
                        detailTable.addCell(new Cell().add(new Paragraph(safe(item.getAssetName()))));
                        detailTable.addCell(new Cell().add(new Paragraph(
                                        item.getTotalQty() != null ? String.valueOf(item.getTotalQty()) : "")));
                        detailTable.addCell(new Cell().add(new Paragraph(safe(item.getSupplierName()))));
                        detailTable.addCell(new Cell().add(new Paragraph(safe(item.getAssetLocation()))));
                        detailTable.addCell(new Cell()
                                        .add(new Paragraph(task.getStatus() != null ? task.getStatus().name() : "")));
                        detailTable.addCell(new Cell().add(new Paragraph(safe(task.getRemarks()))));
                }
                document.add(detailTable);



                // === SIGNATURE BLOCKS ===
                document.add(new Paragraph("\n\n"));
                document.add(new Paragraph("Date of Completion of Verification: " + (cycle.getEndDate() != null ? cycle.getEndDate().toString() : "___________________________"))
                                .setFont(regular).setFontSize(10));
                document.add(new Paragraph("\nRemarks of Verifier (if any):").setFont(regular).setFontSize(10));
                document.add(new Paragraph("________________________________________________________________________")
                                .setFont(regular).setFontSize(10));
                document.add(new Paragraph("\n"));
                
                if (cycle.getVerifierSignatureUrl() != null) {
                        try {
                                Image verifierSig = new Image(ImageDataFactory.create(new URL(cycle.getVerifierSignatureUrl())));
                                verifierSig.scaleToFit(100, 50);
                                verifierSig.setHorizontalAlignment(com.itextpdf.layout.properties.HorizontalAlignment.RIGHT);
                                document.add(verifierSig);
                        } catch (Exception e) {
                                document.add(new Paragraph("Signature: [Image Not Found]").setFont(bold).setFontSize(11).setTextAlignment(TextAlignment.RIGHT));
                        }
                } else {
                        document.add(new Paragraph("Signature: ___________").setFont(bold).setFontSize(11)
                                .setTextAlignment(TextAlignment.RIGHT));
                }
                
                document.add(new Paragraph("Signature of the Verifier with Date").setFont(regular).setFontSize(9)
                                .setTextAlignment(TextAlignment.RIGHT));
                document.add(new Paragraph("\n\n"));
                document.add(new Paragraph("Remarks of the concerned Head of Department (HoD)/ Section in-charge:")
                                .setFont(bold).setFontSize(10));
                document.add(new Paragraph("________________________________________________________________________")
                                .setFont(regular).setFontSize(10));
                document.add(new Paragraph("\n"));
                
                if (cycle.getHodSignatureUrl() != null) {
                        try {
                                Image hodSig = new Image(ImageDataFactory.create(new URL(cycle.getHodSignatureUrl())));
                                hodSig.scaleToFit(100, 50);
                                hodSig.setHorizontalAlignment(com.itextpdf.layout.properties.HorizontalAlignment.RIGHT);
                                document.add(hodSig);
                        } catch (Exception e) {
                                document.add(new Paragraph("Signature: [Image Not Found]").setFont(bold).setFontSize(11).setTextAlignment(TextAlignment.RIGHT));
                        }
                } else {
                        document.add(new Paragraph("Signature: ___________").setFont(bold).setFontSize(11)
                                .setTextAlignment(TextAlignment.RIGHT));
                }

                document.add(new Paragraph("HoD/ Section in-charge's Signature with Date").setFont(regular)
                                .setFontSize(9).setTextAlignment(TextAlignment.RIGHT));

                document.close();
                
                // === PKI CRYPTOGRAPHIC LOCKING ===
                byte[] unsignedPdf = baos.toByteArray();
                try {
                        KeyStore ks = KeyStore.getInstance("PKCS12");
                        ks.load(new ClassPathResource("keystore.p12").getInputStream(), "assetverification".toCharArray());
                        String alias = ks.aliases().nextElement();
                        PrivateKey pk = (PrivateKey) ks.getKey(alias, "assetverification".toCharArray());
                        Certificate[] chain = ks.getCertificateChain(alias);

                        ByteArrayOutputStream signedBaos = new ByteArrayOutputStream();
                        PdfReader reader = new PdfReader(new ByteArrayInputStream(unsignedPdf));
                        PdfSigner signer = new PdfSigner(reader, signedBaos, new StampingProperties());

                        IExternalSignature pks = new PrivateKeySignature(pk, "SHA-256", "BC");
                        signer.signDetached(new BouncyCastleDigest(), pks, chain, null, null, null, 0, PdfSigner.CryptoStandard.CMS);
                        
                        return signedBaos.toByteArray();
                } catch (Exception e) {
                        System.err.println("Failed to cryptographically sign the PDF. Returning unsigned PDF. " + e.getMessage());
                        return unsignedPdf;
                }
        }

        private String safe(String value) {
                return value != null ? value : "";
        }
}
