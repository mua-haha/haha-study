package com.exameditor.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;

@Service
public class QrCodeService {

    private final String baseUrl;

    public QrCodeService(@Value("${app.base-url}") String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public byte[] generateQrCode(Long examId, int width, int height) {
        try {
            String url = baseUrl + "/api/exams/" + examId + "/share-link";
            var writer = new QRCodeWriter();
            var bitMatrix = writer.encode(url, BarcodeFormat.QR_CODE, width, height);

            var outputStream = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", outputStream);
            return outputStream.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("二维码生成失败", e);
        }
    }

    public String getShareUrl(Long examId) {
        return baseUrl + "/api/exams/" + examId + "/share-link";
    }
}
