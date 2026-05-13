package com.assetverification.certificate;

import com.assetverification.report.PdfReportService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CertificateService {

    private final CertificateRequestRepository repository;
    private final PdfReportService pdfReportService;

    public CertificateService(CertificateRequestRepository repository, PdfReportService pdfReportService) {
        this.repository = repository;
        this.pdfReportService = pdfReportService;
    }

    public CertificateRequest createRequest(Long custodianId, Long adminId) {
        CertificateRequest request = new CertificateRequest();
        request.setCustodianId(custodianId);
        request.setAdminId(adminId);
        request.setStatus(CertificateRequest.Status.PENDING);
        return repository.save(request);
    }

    public List<CertificateRequest> getRequestsForCustodian(Long custodianId) {
        return repository.findByCustodianId(custodianId);
    }

    public List<CertificateRequest> getAllRequests() {
        return repository.findAll();
    }

    public CertificateRequest signCertificate(Long id, String signatureUrl) {
        CertificateRequest request = repository.findById(id).orElseThrow(() -> new RuntimeException("Request not found"));
        request.setSignatureUrl(signatureUrl);
        request.setStatus(CertificateRequest.Status.SIGNED);
        return repository.save(request);
    }

    public CertificateRequest submitCertificate(Long id) {
        CertificateRequest request = repository.findById(id).orElseThrow(() -> new RuntimeException("Request not found"));
        request.setStatus(CertificateRequest.Status.SUBMITTED);
        return repository.save(request);
    }

    public byte[] generateCertificatePdf(Long requestId) throws Exception {
        CertificateRequest request = repository.findById(requestId).orElseThrow(() -> new RuntimeException("Request not found"));
        return pdfReportService.generateInventoryCertificate(request.getCustodianId(), request.getSignatureUrl(), request.getCreatedAt());
    }
}
