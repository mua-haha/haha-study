package com.exameditor.controller;

import com.exameditor.service.QrCodeService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/exams/{id}")
public class ShareController {

    private final QrCodeService qrCodeService;

    public ShareController(QrCodeService qrCodeService) {
        this.qrCodeService = qrCodeService;
    }

    @GetMapping("/share-link")
    public ResponseEntity<?> shareLink(@PathVariable Long id) {
        String url = qrCodeService.getShareUrl(id);
        return ResponseEntity.ok(Map.of("url", url));
    }

    @GetMapping("/qrcode")
    public ResponseEntity<byte[]> qrCode(@PathVariable Long id,
                                         @RequestParam(defaultValue = "300") int width,
                                         @RequestParam(defaultValue = "300") int height) {
        byte[] image = qrCodeService.generateQrCode(id, width, height);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(image);
    }
}
