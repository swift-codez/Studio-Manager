package com.vcms.studio.controller;

//import com.vcms.studio.entity.QRCode;
import com.vcms.studio.service.QRCodeService;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@CrossOrigin(origins = "http://localhost:3000")
@RestController
@RequestMapping("/api/qrcode")
public class QRCodeController {

    private final QRCodeService service;

    public QRCodeController(QRCodeService service) {
        this.service = service;
    }

    // Photographer generates QR
    @PostMapping("/generate/{tokenId}")
    public String generate(@PathVariable UUID tokenId) {
        return service.generateForToken(tokenId);
    }
}
