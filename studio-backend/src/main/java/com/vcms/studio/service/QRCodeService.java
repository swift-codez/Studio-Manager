package com.vcms.studio.service;

import com.vcms.studio.entity.AccessToken;
//import com.vcms.studio.entity.QRCode;
import com.vcms.studio.repository.AccessTokenRepository;
//import com.vcms.studio.repository.QRCodeRepository;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import org.springframework.stereotype.Service;


import java.io.File;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class QRCodeService {

//    private final QRCodeRepository qrRepo;
    private final AccessTokenRepository tokenRepo;

    private final String QR_DIR = "storage/qrcodes/";

    public QRCodeService(
                         AccessTokenRepository tokenRepo) {
        this.tokenRepo = tokenRepo;
    }

    public String generateForToken(UUID tokenId) {

        AccessToken token =
                tokenRepo.findById(tokenId)
                        .orElseThrow();

        try {

            String publicLink =
                    "http://localhost:3000/public/" + token.getToken();

            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix =
                    writer.encode(publicLink,
                            BarcodeFormat.QR_CODE,
                            300,
                            300);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", baos);

            return Base64.getEncoder().encodeToString(baos.toByteArray());

        } catch (Exception e) {
            throw new RuntimeException("QR generation failed");
        }
    }
}
