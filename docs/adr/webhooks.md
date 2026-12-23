# Webhook Integration Guide

Sistem webhook memungkinkan aplikasi eksternal menerima notifikasi real-time saat ada event produk.

## Overview

Setiap kali event produk terjadi (`ProductCreated`, `ProductUpdated`, `ProductDeleted`, `ProductStockAdjusted`), webhook aktif akan menerima POST request dengan payload JSON + signature HMAC-SHA256.

## Mendaftarkan Webhook

```bash
curl -X POST http://localhost:8080/api/webhooks \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "url": "https://your-app.com/webhook",
    "secret": "your-webhook-secret-min-16-chars",
    "events": "*",
    "description": "Notify inventory service"
  }'
Response:

json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "url": "https://your-app.com/webhook",
  "events": "*",
  "active": true,
  "description": "Notify inventory service",
  "createdAt": "2026-11-24T15:30:45Z"
}
Parameter
Field	Tipe	Deskripsi
url	string	Endpoint HTTP(S) yang menerima POST
secret	string	Min 16 char, untuk signing payload
events	string	* (semua) atau comma-separated (ProductCreated,ProductUpdated)
description	string	Opsional
Format Payload
Headers
http
POST /webhook HTTP/1.1
Content-Type: application/json
X-Webhook-Signature: sha256=a1b2c3d4e5f6...
X-Webhook-Delivery: 770e8400-...
X-Webhook-Event: ProductCreated
User-Agent: java-enterprise-portfolio/1.0
Body — ProductCreated
json
{
  "product": {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "name": "Laptop",
    "price": 999.99,
    "stock": 5
  },
  "timestamp": "2026-11-24T15:30:45.123Z"
}
Body — ProductStockAdjusted
json
{
  "product": { "id": "...", "name": "Laptop", "price": 999.99, "stock": 10 },
  "oldStock": 5,
  "newStock": 10,
  "timestamp": "..."
}
Verifikasi Signature (Wajib)
JANGAN percaya payload tanpa verifikasi signature. Gunakan secret yang sama.

Java
java
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

public static boolean verify(String payload, String receivedSignature, String secret) {
    try {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        String expected = "sha256=" + HexFormat.of().formatHex(hash);
        return constantTimeEquals(expected, receivedSignature);
    } catch (Exception e) {
        return false;
    }
}

private static boolean constantTimeEquals(String a, String b) {
    if (a.length() != b.length()) return false;
    int result = 0;
    for (int i = 0; i < a.length(); i++) {
        result |= a.charAt(i) ^ b.charAt(i);
    }
    return result == 0;
}
Node.js
javascript
const crypto = require('crypto');

function verify(payload, signature, secret) {
  const expected = 'sha256=' + crypto
    .createHmac('sha256', secret)
    .update(payload)
    .digest('hex');
  return crypto.timingSafeEqual(
    Buffer.from(expected),
    Buffer.from(signature)
  );
}
Python
python
import hmac, hashlib

def verify(payload: bytes, signature: str, secret: str) -> bool:
    expected = 'sha256=' + hmac.new(
        secret.encode(), payload, hashlib.sha256
    ).hexdigest()
    return hmac.compare_digest(expected, signature)
Best Practices untuk Receiver
Verifikasi signature DULU — jangan parse body sebelum signature valid

Gunakan constant-time comparison — hindari timing attack

Idempotent processing — gunakan X-Webhook-Delivery sebagai idempotency key

Return 2xx cepat — proses di background, response < 5 detik

Log signature mismatch — indikator secret salah atau man-in-the-middle

Simpan X-Webhook-Delivery — jika menerima duplicate, skip

Retry Policy
Saat ini webhook delivery bersifat fire-and-forget dengan best-effort — kegagalan hanya di-log. Rencana ke depan: delivery table + retry exponential backoff (see roadmap).

Timeout: connect 3s, read 5s.

Secret Rotation
Register webhook baru dengan secret baru

Update receiver untuk accept kedua secret (transisi)

Hapus webhook lama setelah 24 jam

Deaktivasi
bash
curl -X DELETE http://localhost:8080/api/webhooks/{id} \
  -H "Authorization: Bearer $ADMIN_TOKEN"
Webhook inactive tidak akan menerima event baru, tapi data tetap tersimpan untuk audit.

Limitasi Saat Ini
Aspek	Status
Retry otomatis	❌ Belum (fire-and-forget + log)
Delivery history	❌ Belum (akan ada di roadmap)
Webhook secret rotation UI	❌ Belum (manual DB)
Event filtering granular	⚠️ Basic (comma list atau *)
Rate limiting outbound	❌ Belum
Metrics delivery success/fail	❌ Belum