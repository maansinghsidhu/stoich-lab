# Kebijakan Privasi — StoichLab

**Tanggal Efektif:** 27 Desember 2026  
**Pengembang:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Alamat:** 89 Queens Head Road, Birmingham, UK  

## 1. Offline-Pertama & Tanpa Akun Wajib
StoichLab melakukan penguraian massa molar, penyeimbangan persamaan kimia, stoikiometri reagen pembatas, pemecahan kurva titrasi pH, dan perenderan orbital periodik **100% secara lokal di perangkat Anda**. Anda tidak perlu membuat akun atau masuk untuk menggunakan alat laboratorium inti.

## 2. Izin
StoichLab meminta **nol izin runtime sensitif** (tanpa kamera, kontak, lokasi, atau akses penyimpanan latar belakang). Saat menggunakan ekstraktor foto lab AI Pro opsional, StoichLab menggunakan Android Photo Picker tanpa izin sehingga hanya gambar yang Anda pilih secara eksplisit yang diproses.

## 3. Sinkronisasi Cloud Opsional & Pemrosesan AI
- **Google Sign-In & Sinkronisasi Cloud Firestore (Opsional):** Jika Anda memilih untuk masuk melalui Google Credential Manager, identitas Firebase Authentication Anda (`stoich-lab-ei196`) dan buku kerja lab yang disinkronkan disimpan secara ketat di bawah jalur pengguna pribadi Anda di database Firestore `stoich-lab`.
- **Firebase AI Logic (Gemini 2.5 Flash):** Saat Anda mengirimkan foto lab atau prompt persamaan dalam mode Pro, hanya prompt atau gambar yang dipilih tersebut yang dikirim ke Google Gemini melalui Firebase AI Logic untuk mengekstrak data stoikiometri.
- **Google Play Billing:** Langganan dan buka kunci seumur hidup diproses langsung oleh Google Play. Northfield Software LTD tidak mengumpulkan atau menyimpan detail kartu pembayaran.

## 4. Penghapusan Data & Kontak
Anda dapat menghapus buku kerja lokal kapan saja di dalam tab Buku Kerja, keluar, atau meminta penghapusan akun/catatan cloud lengkap dengan mengirim email ke `maanindersinghsidhu@gmail.com`.
