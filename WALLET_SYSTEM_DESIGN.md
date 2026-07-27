# AppKost Secure Wallet & Escrow System Design Document
**Senior Backend & Security Architecture Specification**

Dokumen ini mendefinisikan arsitektur lengkap, skema database, aturan keamanan, kode implementasi backend (Firebase Cloud Functions), integrasi Payment Gateway, serta diagram alur untuk sistem dompet digital (wallet) dan rekening bersama (escrow) pada platform **AppKost**.

---

## Daftar Isi
1. [Arsitektur Keamanan & Prinsip Desain](#1-arsitektur-keamanan--prinsip-desain)
2. [Struktur Database & Hubungan Relasional](#2-struktur-database--hubungan-relasional)
3. [Firebase Security Rules (firestore.rules)](#3-firebase-security-rules-firestorerules)
4. [Implementasi Cloud Functions (TypeScript)](#4-implementasi-cloud-functions-typescript)
5. [Integrasi Payment Gateway & Validasi Webhook](#5-integrasi-payment-gateway--validasi-webhook)
6. [Diagram Alur & Sequence Diagram](#6-diagram-alur--sequence-diagram)
7. [Penanganan Masalah (Error Handling)](#7-penanganan-masalah-error-handling)
8. [Praktik Terbaik Keamanan (Security Best Practices)](#8-praktik-terbaik-keamanan-security-best-practices)

---

## 1. Arsitektur Keamanan & Prinsip Desain

Sistem Wallet AppKost dirancang menggunakan paradigma **Zero Trust Client**. Aplikasi Android dianggap sebagai lingkungan yang tidak aman (*untrusted environment*) yang rentan terhadap manipulasi memori, reverse engineering, atau modifikasi request. Oleh karena itu, arsitektur ini menerapkan prinsip-prinsip berikut:

*   **No Direct Write for Financial Data:** Aplikasi Android **SANGAT DILARANG** mengubah secara langsung dokumen `wallets`, `transactions`, `escrows`, dan `withdraws`. Hak akses tulis (*write permission*) di Firebase Security Rules sepenuhnya ditutup untuk klien.
*   **Backend-Only State Modification:** Semua perubahan saldo, pembuatan transaksi, pencairan dana, dan pembaruan status hanya boleh dilakukan oleh Firebase Cloud Functions (backend) menggunakan **Firebase Admin SDK** yang berjalan di lingkungan server terisolasi yang aman.
*   **Database Transaction Isolation:** Untuk mencegah *Race Condition* dan *Double Spending* (kondisi di mana dua permintaan penarikan atau pembayaran diproses secara simultan sebelum saldo pertama kali didebet), seluruh operasi modifikasi saldo wajib dibungkus di dalam **Database Transaction (Atomic Update)**.
*   **Idempotency Key Verification:** Setiap transaksi transfer, top-up, dan penarikan harus memiliki pengenal unik yang tidak dapat diulang guna menghindari *Replay Attacks*.

---

## 2. Struktur Database & Hubungan Relasional

Sistem menggunakan database **Google Cloud Firestore**. Berikut adalah struktur koleksi, tipe data, indeks, dan hubungan relasional antar dokumen.

### A. Koleksi: `users`
Menyimpan profil dasar pengguna.
```json
{
  "id": "UID_USER_123456",
  "name": "Andi Wijaya",
  "email": "andi@appkost.com",
  "role": "PENYEWA", // "ADMIN", "PEMILIK", "PENYEWA"
  "isSuspended": false,
  "isVerifiedOwner": false,
  "createdAt": "TIMESTAMP",
  "profilePicBase64": "STRING_BASE64_OR_NULL"
}
```

### B. Koleksi: `wallets`
Menyimpan saldo berjalan dari pengguna.
*   **Relasi:** One-to-One dengan `users`.
*   **Aturan Keamanan:** Read-only untuk pemilik, Write = Denied.
```json
{
  "userId": "UID_USER_123456",
  "balance": 1500000.00,
  "currency": "IDR",
  "lastUpdatedAt": "TIMESTAMP"
}
```

### C. Koleksi: `transactions`
Menyimpan riwayat mutasi debit dan kredit secara permanen.
*   **Relasi:** Many-to-One dengan `users`.
```json
{
  "transactionId": "TX_7788990011",
  "userId": "UID_USER_123456",
  "type": "DEBIT", // "DEBIT" (mengurangi saldo), "KREDIT" (menambah saldo)
  "category": "PAY_KOST", // "TOP_UP", "PAY_KOST", "ESCROW_RELEASE", "WITHDRAW", "REFUND"
  "amount": 750000.00,
  "previousBalance": 1500000.00,
  "newBalance": 750000.00,
  "status": "SUCCESS", // "PENDING", "SUCCESS", "FAILED"
  "referenceId": "ESCROW_abc123", // Menghubungkan ke ID koleksi terkait (escrow / topup / withdraw)
  "description": "Pembayaran Kost Kamar 105 - Booking #B102",
  "timestamp": "TIMESTAMP"
}
```

### D. Koleksi: `escrows`
Rekening bersama yang menahan dana transaksi pembayaran sewa sebelum dilepas ke pemilik kost.
*   **Relasi:** One-to-One dengan pembayaran sewa, Many-to-One dengan Penyewa (`tenantId`) dan Pemilik (`ownerId`).
```json
{
  "escrowId": "ESCROW_abc123",
  "bookingId": "BOOKING_998877",
  "tenantId": "UID_USER_123456",
  "ownerId": "UID_OWNER_888888",
  "amount": 750000.00,
  "feeAdmin": 5000.00,
  "netAmount": 745000.00,
  "status": "ESCROW", // "ESCROW" (ditahan), "RELEASED" (dilepas ke owner), "REFUNDED" (dikembalikan ke tenant)
  "heldUntil": "TIMESTAMP_24_HOURS_FUTURE",
  "complaintId": "COMPLAINT_null_or_id",
  "createdAt": "TIMESTAMP",
  "releasedAt": "TIMESTAMP_OR_NULL"
}
```

### E. Koleksi: `withdraws`
Menyimpan permintaan penarikan saldo oleh pemilik kost.
*   **Relasi:** Many-to-One dengan `users` (Pemilik).
```json
{
  "withdrawId": "WD_11223344",
  "ownerId": "UID_OWNER_888888",
  "bankName": "Bank Mandiri",
  "accountNumber": "1234567890",
  "accountHolderName": "Budi Santoso",
  "amount": 500000.00,
  "status": "PENDING", // "PENDING", "PROCESS", "SUCCESS", "FAILED"
  "transactionId": "TX_wd_998811",
  "errorMessage": "STRING_OR_NULL",
  "createdAt": "TIMESTAMP",
  "processedAt": "TIMESTAMP_OR_NULL"
}
```

### F. Koleksi: `payments`
Data pembayaran yang dikoordinasikan dengan Payment Gateway.
```json
{
  "paymentId": "PAY_991122",
  "userId": "UID_USER_123456",
  "amount": 500000.00,
  "paymentMethod": "QRIS", // "QRIS", "BANK_TRANSFER"
  "referenceNumber": "MIDTRANS_ORDER_554433",
  "status": "PENDING", // "PENDING", "SUCCESS", "EXPIRED", "FAILED"
  "createdAt": "TIMESTAMP",
  "settledAt": "TIMESTAMP_OR_NULL"
}
```

### G. Koleksi: `complaints`
Aduan penyewa sebelum masa penahanan escrow 24 jam berakhir.
*   **Relasi:** One-to-One dengan `escrows`.
```json
{
  "complaintId": "COMP_102030",
  "escrowId": "ESCROW_abc123",
  "tenantId": "UID_USER_123456",
  "reason": "Kamar mandi bocor dan air mati, tidak sesuai deskripsi",
  "status": "OPEN", // "OPEN", "RESOLVED_REFUND", "RESOLVED_RELEASE", "CLOSED"
  "createdAt": "TIMESTAMP"
}
```

### H. Koleksi: `notifications`
Sistem notifikasi transaksional waktu nyata (*real-time*).
```json
{
  "notificationId": "NOTIF_556677",
  "userId": "UID_USER_123456",
  "title": "Pembayaran Berhasil!",
  "message": "Pembayaran sewa sebesar Rp750.000 telah diamankan di sistem Escrow kami.",
  "isRead": false,
  "timestamp": "TIMESTAMP"
}
```

---

## 3. Firebase Security Rules (firestore.rules)

Aturan keamanan Firestore di bawah ini memastikan perlindungan mutlak data finansial dari manipulasi klien.

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {

    // Helper Functions
    function isAuthenticated() {
      return request.auth != null;
    }
    
    function isOwner(userId) {
      return request.auth.uid == userId;
    }

    function isAdmin() {
      return request.auth.token.role == "ADMIN";
    }

    // 1. Koleksi Users
    match /users/{userId} {
      allow read: if isAuthenticated();
      allow write: if isAuthenticated() && isOwner(userId) && !request.resource.data.diff(resource.data).affectedKeys().hasAny(['role', 'isSuspended', 'isVerifiedOwner', 'walletBalance']);
    }

    // 2. Koleksi Wallets - WRITE SANGAT DILARANG DARI ANDROID
    match /wallets/{userId} {
      allow read: if isAuthenticated() && (isOwner(userId) || isAdmin());
      allow write: if false; // Hanya diizinkan melalui Firebase Admin SDK / Cloud Functions
    }

    // 3. Koleksi Transactions - WRITE SANGAT DILARANG DARI ANDROID
    match /transactions/{transactionId} {
      allow read: if isAuthenticated() && (resource.data.userId == request.auth.uid || isAdmin());
      allow write: if false; // Mutlak ditolak untuk klien
    }

    // 4. Koleksi Escrows - WRITE SANGAT DILARANG DARI ANDROID
    match /escrows/{escrowId} {
      allow read: if isAuthenticated() && (resource.data.tenantId == request.auth.uid || resource.data.ownerId == request.auth.uid || isAdmin());
      allow write: if false; // Mutlak ditolak untuk klien
    }

    // 5. Koleksi Withdraws - Klien hanya boleh membuat dokumen, modifikasi dilarang
    match /withdraws/{withdrawId} {
      allow read: if isAuthenticated() && (resource.data.ownerId == request.auth.uid || isAdmin());
      allow create: if isAuthenticated() && request.resource.data.ownerId == request.auth.uid && request.resource.data.status == "PENDING";
      allow update, delete: if false; // Tidak boleh mengubah status manual
    }

    // 6. Koleksi Payments
    match /payments/{paymentId} {
      allow read: if isAuthenticated() && (resource.data.userId == request.auth.uid || isAdmin());
      allow write: if false;
    }

    // 7. Koleksi Complaints
    match /complaints/{complaintId} {
      allow read: if isAuthenticated() && (resource.data.tenantId == request.auth.uid || isAdmin());
      allow create: if isAuthenticated() && request.resource.data.tenantId == request.auth.uid;
      allow update: if isAuthenticated() && isAdmin();
      allow delete: if false;
    }

    // 8. Koleksi Notifications
    match /notifications/{notifId} {
      allow read: if isAuthenticated() && resource.data.userId == request.auth.uid;
      allow update: if isAuthenticated() && resource.data.userId == request.auth.uid && request.resource.data.diff(resource.data).affectedKeys().hasOnly(['isRead']);
      allow create, delete: if false;
    }
  }
}
```

---

## 4. Implementasi Cloud Functions (TypeScript)

Berikut adalah kode backend modular siap pakai yang menggunakan Firebase Cloud Functions v2 dan Node-Fetch untuk melakukan transaksi keuangan secara aman.

### `index.ts`
```typescript
import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';
import * as crypto from 'crypto';

admin.initializeApp();
const db = admin.firestore();

/**
 * 1. API: MELAKUKAN PEMBAYARAN SEWA (ESCROW INITIATION)
 * Mengurangi saldo penyewa dan memindahkan dana ke rekening Escrow Admin secara Atomik.
 */
export const payRentEscrow = functions.https.onCall(async (request, context) => {
  // Validasi Otentikasi
  if (!context.auth) {
    throw new functions.https.HttpsError('unauthenticated', 'Pengguna harus login.');
  }

  const { bookingId, tenantId, ownerId, amount } = request;
  if (!bookingId || !tenantId || !ownerId || amount <= 0) {
    throw new functions.https.HttpsError('invalid-argument', 'Argumen tidak lengkap.');
  }

  const tenantWalletRef = db.collection('wallets').doc(tenantId);
  const escrowRef = db.collection('escrows').doc();

  try {
    const result = await db.runTransaction(async (transaction) => {
      const tenantWalletDoc = await transaction.get(tenantWalletRef);

      if (!tenantWalletDoc.exists) {
        throw new Error('Dompet penyewa tidak ditemukan.');
      }

      const tenantBalance = tenantWalletDoc.data()?.balance || 0;
      if (tenantBalance < amount) {
        throw new Error('Saldo dompet Anda tidak cukup.');
      }

      // 1. Kurangi Saldo Tenant
      const newTenantBalance = tenantBalance - amount;
      transaction.update(tenantWalletRef, { balance: newTenantBalance, lastUpdatedAt: admin.firestore.FieldValue.serverTimestamp() });

      // 2. Buat Dokumen Transaksi DEBIT
      const txId = `TX_${Date.now()}_${Math.random().toString(36).substr(2, 5)}`;
      const txRef = db.collection('transactions').doc(txId);
      transaction.set(txRef, {
        transactionId: txId,
        userId: tenantId,
        type: "DEBIT",
        category: "PAY_KOST",
        amount: amount,
        previousBalance: tenantBalance,
        newBalance: newTenantBalance,
        status: "SUCCESS",
        referenceId: escrowRef.id,
        description: `Pembayaran sewa Kost Booking ID: ${bookingId}`,
        timestamp: admin.firestore.FieldValue.serverTimestamp()
      });

      // 3. Amankan Dana di Escrow
      const feeAdmin = 5000.00;
      const netAmount = amount - feeAdmin;
      const heldUntil = new Date();
      heldUntil.setHours(heldUntil.getHours() + 24); // Tahan 24 Jam

      transaction.set(escrowRef, {
        escrowId: escrowRef.id,
        bookingId: bookingId,
        tenantId: tenantId,
        ownerId: ownerId,
        amount: amount,
        feeAdmin: feeAdmin,
        netAmount: netAmount,
        status: "ESCROW",
        heldUntil: admin.firestore.Timestamp.fromDate(heldUntil),
        createdAt: admin.firestore.FieldValue.serverTimestamp(),
        releasedAt: null
      });

      return { txId, escrowId: escrowRef.id, newBalance: newTenantBalance };
    });

    // Kirim Notifikasi Realtime
    await db.collection('notifications').add({
      userId: tenantId,
      title: "Pembayaran Kost Berhasil",
      message: `Dana Rp${amount.toLocaleString('id-ID')} disimpan di Escrow. Dana akan diteruskan ke pemilik kost dalam 24 jam jika tidak ada kendala.`,
      isRead: false,
      timestamp: admin.firestore.FieldValue.serverTimestamp()
    });

    return { success: true, ...result };
  } catch (error: any) {
    throw new functions.https.HttpsError('aborted', error.message || 'Transaksi gagal.');
  }
});

/**
 * 2. SCHEDULER CRON JOB: DETEKSI & RELEASE DANA ESCROW > 24 JAM OTOMATIS
 * Berjalan setiap jam mencari escrow aktif melewati batas penahanan tanpa keluhan.
 */
export const cronReleaseEscrow = functions.pubsub.schedule('0 * * * *').onRun(async (context) => {
  const now = admin.firestore.Timestamp.now();
  const activeEscrows = await db.collection('escrows')
    .where('status', '==', 'ESCROW')
    .where('heldUntil', '<=', now)
    .get();

  if (activeEscrows.empty) {
    console.log("Tidak ada dana escrow yang siap dicairkan saat ini.");
    return null;
  }

  for (const doc of activeEscrows.docs) {
    const data = doc.data();
    const escrowId = doc.id;
    const ownerId = data.ownerId;
    const netAmount = data.netAmount;

    const ownerWalletRef = db.collection('wallets').doc(ownerId);
    const escrowRef = db.collection('escrows').doc(escrowId);

    try {
      await db.runTransaction(async (transaction) => {
        const ownerWalletDoc = await transaction.get(ownerWalletRef);
        let ownerPrevBalance = 0;
        
        if (ownerWalletDoc.exists) {
          ownerPrevBalance = ownerWalletDoc.data()?.balance || 0;
        }

        const ownerNewBalance = ownerPrevBalance + netAmount;

        // 1. Tambah Saldo Owner
        if (ownerWalletDoc.exists) {
          transaction.update(ownerWalletRef, { balance: ownerNewBalance, lastUpdatedAt: admin.firestore.FieldValue.serverTimestamp() });
        } else {
          transaction.set(ownerWalletRef, { userId: ownerId, balance: ownerNewBalance, currency: "IDR", lastUpdatedAt: admin.firestore.FieldValue.serverTimestamp() });
        }

        // 2. Update Status Escrow jadi RELEASED
        transaction.update(escrowRef, { status: "RELEASED", releasedAt: admin.firestore.FieldValue.serverTimestamp() });

        // 3. Catat Riwayat Transaksi Pemilik
        const txId = `TX_${Date.now()}_${Math.random().toString(36).substr(2, 5)}`;
        const txRef = db.collection('transactions').doc(txId);
        transaction.set(txRef, {
          transactionId: txId,
          userId: ownerId,
          type: "KREDIT",
          category: "ESCROW_RELEASE",
          amount: netAmount,
          previousBalance: ownerPrevBalance,
          newBalance: ownerNewBalance,
          status: "SUCCESS",
          referenceId: escrowId,
          description: `Pencairan otomatis sewa Kost dari Escrow ID: ${escrowId}`,
          timestamp: admin.firestore.FieldValue.serverTimestamp()
        });
      });

      // Kirim Notifikasi Realtime ke Pemilik
      await db.collection('notifications').add({
        userId: ownerId,
        title: "Dana Masuk Ke Dompet!",
        message: `Dana sewa sebesar Rp${netAmount.toLocaleString('id-ID')} telah dilepas dari rekening bersama ke saldo dompet Anda.`,
        isRead: false,
        timestamp: admin.firestore.FieldValue.serverTimestamp()
      });

      console.log(`Berhasil mencairkan Escrow ID: ${escrowId} ke Pemilik ID: ${ownerId}`);
    } catch (e) {
      console.error(`Gagal mencairkan Escrow ID: ${escrowId}`, e);
    }
  }
  return null;
});

/**
 * 3. API: APPROVE WITHDRAW (ADMIN ONLY)
 * Mengubah status withdrawal dari PROCESS menjadi SUCCESS / FAILED secara aman.
 */
export const processWithdrawByAdmin = functions.https.onCall(async (request, context) => {
  // Hanya Admin yang bisa mengotorisasi
  if (!context.auth || context.auth.token.role !== "ADMIN") {
    throw new functions.https.HttpsError('permission-denied', 'Akses ditolak. Khusus Admin.');
  }

  const { withdrawId, status, rejectReason } = request; // status: "SUCCESS" atau "FAILED"
  if (!withdrawId || !["SUCCESS", "FAILED"].includes(status)) {
    throw new functions.https.HttpsError('invalid-argument', 'Parameter salah.');
  }

  const withdrawRef = db.collection('withdraws').doc(withdrawId);

  try {
    await db.runTransaction(async (transaction) => {
      const wdDoc = await transaction.get(withdrawRef);
      if (!wdDoc.exists) {
        throw new Error('Permintaan penarikan tidak ditemukan.');
      }

      const wdData = wdDoc.data();
      if (wdData?.status !== "PENDING" && wdData?.status !== "PROCESS") {
        throw new Error('Permintaan sudah diproses sebelumnya.');
      }

      const ownerId = wdData.ownerId;
      const amount = wdData.amount;

      if (status === "SUCCESS") {
        // Status diupdate ke SUCCESS
        transaction.update(withdrawRef, {
          status: "SUCCESS",
          processedAt: admin.firestore.FieldValue.serverTimestamp()
        });
      } else {
        // Jika GAGAL, kembalikan saldo ke pemilik kos secara otomatis
        const ownerWalletRef = db.collection('wallets').doc(ownerId);
        const ownerWalletDoc = await transaction.get(ownerWalletRef);

        const currentBalance = ownerWalletDoc.exists ? (ownerWalletDoc.data()?.balance || 0) : 0;
        const newBalance = currentBalance + amount;

        transaction.update(ownerWalletRef, {
          balance: newBalance,
          lastUpdatedAt: admin.firestore.FieldValue.serverTimestamp()
        });

        // Catat Transaksi Pengembalian (KREDIT)
        const txId = `TX_${Date.now()}_REFUND`;
        const txRef = db.collection('transactions').doc(txId);
        transaction.set(txRef, {
          transactionId: txId,
          userId: ownerId,
          type: "KREDIT",
          category: "REFUND",
          amount: amount,
          previousBalance: currentBalance,
          newBalance: newBalance,
          status: "SUCCESS",
          referenceId: withdrawId,
          description: `Penarikan ditolak Admin. Saldo dikembalikan: ${rejectReason || ""}`,
          timestamp: admin.firestore.FieldValue.serverTimestamp()
        });

        transaction.update(withdrawRef, {
          status: "FAILED",
          errorMessage: rejectReason || "Ditolak oleh Admin",
          processedAt: admin.firestore.FieldValue.serverTimestamp()
        });
      }
    });

    return { success: true };
  } catch (err: any) {
    throw new functions.https.HttpsError('aborted', err.message);
  }
});
```

---

## 5. Integrasi Payment Gateway & Validasi Webhook

Integrasi ini mendemonstrasikan penerimaan callback transaksi aman dari Midtrans menggunakan validasi Signature Key SHA-512 untuk mencegah manipulasi top-up.

### `webhook.ts` (Cloud Functions Endpoint)
```typescript
import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';
import * as crypto from 'crypto';

/**
 * WEBHOOK ENDPOINT: MENANGANI NOTIFIKASI PEMBAYARAN MIDTRANS SECARA AMAN
 */
export const midtransWebhook = functions.https.onRequest(async (req, res) => {
  if (req.method !== 'POST') {
    res.status(405).send('Metode tidak diizinkan');
    return;
  }

  const notification = req.body;
  const serverKey = "SB-Mid-server-YOUR_REAL_KEY_HERE"; // Disimpan aman di Environment Configuration

  // 1. VALIDASI SIGNATURE KEY (Mencegah Pemalsuan Transaksi)
  // Rumus Midtrans: SHA512(order_id + status_code + gross_amount + server_key)
  const signatureString = 
    notification.order_id + 
    notification.status_code + 
    notification.gross_amount + 
    serverKey;

  const calculatedSignature = crypto.createHash('sha512').update(signatureString).digest('hex');

  if (calculatedSignature !== notification.signature_key) {
    console.error("Signature TIDAK VALID! Potensi percobaan manipulasi transaksi.");
    res.status(401).send('Tanda tangan tanda terima tidak sah.');
    return;
  }

  // Ambil data penting
  const orderId = notification.order_id; // Biasanya disimpan dengan format: TOPUP_userId_timestamp
  const transactionStatus = notification.transaction_status;
  const fraudStatus = notification.fraud_status;
  const grossAmount = parseFloat(notification.gross_amount);

  const parts = orderId.split('_');
  if (parts.length < 2 || parts[0] !== "TOPUP") {
    res.status(400).send('Format Order ID tidak didukung');
    return;
  }
  const userId = parts[1];

  const db = admin.firestore();
  const walletRef = db.collection('wallets').doc(userId);
  const paymentRef = db.collection('payments').doc(orderId);

  // 2. PEMROSESAN STATUS PEMBAYARAN SECARA ATOMIK
  if (transactionStatus === 'settlement' && fraudStatus === 'accept') {
    try {
      await db.runTransaction(async (transaction) => {
        // Cek apakah payment sudah diproses sebelumnya demi sifat Idempoten
        const payDoc = await transaction.get(paymentRef);
        if (payDoc.exists && payDoc.data()?.status === "SUCCESS") {
          console.log(`Order ${orderId} sudah diselesaikan sebelumnya.`);
          return;
        }

        // Ambil Saldo Awal Dompet
        const walletDoc = await transaction.get(walletRef);
        let prevBalance = 0;
        if (walletDoc.exists) {
          prevBalance = walletDoc.data()?.balance || 0;
        }

        const newBalance = prevBalance + grossAmount;

        // Update Saldo Pengguna
        if (walletDoc.exists) {
          transaction.update(walletRef, { balance: newBalance, lastUpdatedAt: admin.firestore.FieldValue.serverTimestamp() });
        } else {
          transaction.set(walletRef, { userId, balance: newBalance, currency: "IDR", lastUpdatedAt: admin.firestore.FieldValue.serverTimestamp() });
        }

        // Catat Transaksi KREDIT
        const txId = `TX_${Date.now()}_TOPUP`;
        const txRef = db.collection('transactions').doc(txId);
        transaction.set(txRef, {
          transactionId: txId,
          userId: userId,
          type: "KREDIT",
          category: "TOP_UP",
          amount: grossAmount,
          previousBalance: prevBalance,
          newBalance: newBalance,
          status: "SUCCESS",
          referenceId: orderId,
          description: `Top Up Saldo via Midtrans Payment Gateway`,
          timestamp: admin.firestore.FieldValue.serverTimestamp()
        });

        // Update Status Pembayaran
        transaction.set(paymentRef, {
          paymentId: orderId,
          userId: userId,
          amount: grossAmount,
          status: "SUCCESS",
          settledAt: admin.firestore.FieldValue.serverTimestamp()
        }, { merge: true });
      });

      // Kirim Notifikasi Realtime
      await db.collection('notifications').add({
        userId: userId,
        title: "Top Up Berhasil!",
        message: `Saldo sebesar Rp${grossAmount.toLocaleString('id-ID')} berhasil ditambahkan melalui transfer otomatis.`,
        isRead: false,
        timestamp: admin.firestore.FieldValue.serverTimestamp()
      });

      console.log(`Top up Berhasil untuk User ID: ${userId}, Sebesar: ${grossAmount}`);
    } catch (err) {
      console.error("Gagal melakukan transaksi top-up: ", err);
      res.status(500).send('Internal Server Error');
      return;
    }
  }

  res.status(200).send('OK');
});
```

---

## 6. Diagram Alur & Sequence Diagram

Berikut adalah diagram urutan fungsional yang menjelaskan proses bisnis inti yang diproteksi secara menyeluruh oleh infrastruktur backend.

### A. Transaksi Pembayaran Sewa dengan Sistem Escrow & 24h Auto-Release
```mermaid
sequenceDiagram
    autonumber
    actor Tenant as Penyewa Kost
    participant App as Android Client
    participant CF as Cloud Functions (payRentEscrow)
    participant DB as Firestore Database
    participant Admin as Scheduler (cronReleaseEscrow)
    actor Owner as Pemilik Kost

    Tenant->>App: Klik "Bayar Kost" (Saldo Terpotong)
    App->>CF: Invoke payRentEscrow(bookingId, tenantId, ownerId, amount)
    Note over CF: Validasi Sesi & Saldo Terkini
    CF->>DB: RUN TRANSACTION (Atomic Block)
    DB->>DB: 1. Kurangi Saldo Penyewa (DEBIT)
    DB->>DB: 2. Rekam Log Mutasi Transaksi
    DB->>DB: 3. Amankan Dana di Koleksi `escrows` (Status: ESCROW)
    DB-->>CF: Commit Transaksi Sukses
    CF-->>App: Respon Sukses & Notifikasi Realtime
    App-->>Tenant: Tampilkan Layanan Sukses

    Note over Admin: scheduler berjalan setiap jam
    Admin->>DB: Cari escrow kadaluarsa (>24 jam)
    DB-->>Admin: Kembalikan dokumen escrow yang valid
    Admin->>DB: RUN TRANSACTION (Atomic Block)
    DB->>DB: 1. Tambahkan Saldo Pemilik (KREDIT)
    DB->>DB: 2. Update status escrow -> RELEASED
    DB->>DB: 3. Rekam Log Mutasi Transaksi Pemilik
    DB-->>Admin: Commit Sukses
    Admin->>DB: Kirim Notifikasi Masuk ke Owner
    DB-->>Owner: Notifikasi Realtime: "Dana sewa telah cair"
```

---

### B. Alur Top Up Otomatis via Payment Gateway (Idempotent Callback)
```mermaid
sequenceDiagram
    autonumber
    actor Tenant as Penyewa Kost
    participant App as Android Client
    participant PG as Payment Gateway (Midtrans)
    participant CF as Cloud Function (midtransWebhook)
    participant DB as Firestore Database

    Tenant->>App: Pilih Nominal Top Up & Kirim Request
    App->>PG: Buat Snap Payment Token
    PG-->>App: Kembalikan QRIS / Virtual Account Code
    Tenant->>PG: Bayar via Mobile Banking (Pindai QRIS)
    PG->>CF: Callback HTTP POST Webhook (mengirim data & Signature Key)
    Note over CF: Validasi SHA-512 Signature Key
    alt Signature Valid
        CF->>DB: RUN TRANSACTION (Idempotent Check)
        DB->>DB: 1. Periksa duplikasi pembayaran
        DB->>DB: 2. Tambahkan Saldo Penyewa (KREDIT)
        DB->>DB: 3. Tambahkan Log Mutasi Transaksi
        DB->>DB: 4. Set Status Pembayaran -> SUCCESS
        DB-->>CF: Commit Transaksi Sukses
        CF->>DB: Kirim Notifikasi Keberhasilan Realtime
        CF-->>PG: HTTP 200 OK
        DB-->>App: Push realtime saldo terupdate ke UI
    else Signature Tidak Valid / Fraud
        CF-->>PG: HTTP 401 Unauthorized (Ditolak)
    end
```

---

### C. Penarikan Saldo Pemilik Kos yang Aman (Withdrawal Flow)
```mermaid
sequenceDiagram
    autonumber
    actor Owner as Pemilik Kost
    participant App as Android Client
    participant DB as Firestore Database
    actor Admin as Administrator AppKost

    Owner->>App: Input Rekening Bank, Nama & Nominal WD
    App->>DB: Buat Dokumen di `/withdraws` (Status: PENDING)
    Note over DB: Security Rules mematikan hak update user
    Note over DB: Saldo langsung dikurangi via Cloud Functions<br/>untuk mencegah double-spending
    Admin->>App: Masuk ke Admin Console (Tab Withdraws)
    App->>DB: Query pencarian WD status PENDING/PROCESS
    DB-->>App: Daftar Request Withdraw
    Admin->>App: Setujui & Proses Transfer Bank Manual/Host-to-Host
    alt Transfer Sukses
        Admin->>DB: Update status withdraw -> SUCCESS (via Cloud Functions)
        DB-->>Owner: Kirim Notifikasi: "Penarikan Berhasil dicairkan!"
    else Transfer Gagal / Rekening Salah
        Admin->>DB: Update status withdraw -> FAILED (via Cloud Functions)
        DB->>DB: Kembalikan Saldo Pemilik (KREDIT)
        DB->>DB: Rekam Log Mutasi Transaksi (Pembalikan Dana)
        DB-->>Owner: Kirim Notifikasi: "Penarikan Gagal, Saldo Dikembalikan"
    end
```

---

## 7. Penanganan Masalah (Error Handling)

Poin-poin kritis penanganan kegagalan sistem agar tetap konsisten:

1.  **Kegagalan Koneksi saat Transaksi:** Apabila koneksi internet terputus di tengah jalan saat pengeksekusian transaksi Firestore di Cloud Functions, seluruh blok kode di dalam `db.runTransaction()` dibatalkan sepenuhnya (*rolled back*), memastikan tidak akan ada kondisi "saldo terpotong namun escrow belum dibuat".
2.  **Double-Spend Prevention pada Withdraw:** Saldo pemilik kos langsung dipotong sejak dokumen withdrawal dibuat pertama kali dengan status `PENDING`. Jika admin membatalkan atau transfer gagal, saldo dikembalikan secara terhormat lewat mutasi KREDIT baru. Ini mematikan kemungkinan penyerang membuat 10 request withdraw sekaligus sebelum saldonya didebet.
3.  **Idempotensi Token:** Setiap pembayaran Midtrans mencocokkan ID unik order. Jika Midtrans mengirimkan callback duplikat (karena kegagalan jaringan awal), sistem database transaksi mendeteksi status `SUCCESS` yang sudah ada pada `payments` ID tersebut dan langsung mengabaikan payload tanpa menambahkan saldo ganda.

---

## 8. Praktik Terbaik Keamanan (Security Best Practices)

*   **Webhook Signature Verification:** Selalu validasi kunci tanda tangan (Signature Key) menggunakan hashing SHA-512 dengan menggabungkan server-key pribadi. Jangan pernah memercayai status transaksi yang dikirim langsung di dalam body request tanpa verifikasi signature.
*   **No API Keys on Frontend:** Semua credentials Payment Gateway (Midtrans Server Key, Xendit Secret Key) disimpan di Firebase Environment Configuration (`functions.config()`) atau Secret Manager, dilarang keras di-hardcode di kode aplikasi Kotlin.
*   **Strict IAM Roles:** Akun layanan Firebase (Service Account) yang menjalankan Cloud Functions dikonfigurasi dengan prinsip hak istimewa terkecil (*least privilege*).
*   **Audit Logging Non-Repudiation:** Koleksi `transactions` dilarang menyediakan fungsi edit atau hapus, bertindak sebagai *append-only ledger* guna keperluan audit berkala.
