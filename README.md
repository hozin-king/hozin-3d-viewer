# Hozin 3D Viewer

Penampil mesh 3D (OBJ) aset FF22LAN/BUSSID, kode sendiri, APK kecil tanpa
pustaka pihak ketiga. Renderer OpenGL ES 2.0 ditulis sendiri.

Fitur:
- Contoh mesh terbundel hasil ekstrak OBB FF22LAN 1.70.0: AK-47
  (`1P_PW_AK47`), Roadster (`Vehicle_Roadster_Default_LOD0`), motor
  (`MOTO_Body_LOD0`), rumah kota (`Town_House009_LOD0`), lengkap dengan
  kodename hash pada nama berkas model.
- Buka berkas OBJ sendiri dari penyimpanan (hasil ekstrak aset apa pun).
- Geser untuk memutar, cubit untuk zoom, putar otomatis, mode wireframe.
- Riwayat berkas terakhir disimpan di SQLite lokal.
- UI glassmorphism, panel kaca di atas viewport 3D.

Build dan rilis hanya lewat GitHub Actions: push tag `v*` (atau jalankan
workflow manual dengan versi), APK bertanda tangan keystore dari GitHub
Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`,
`KEY_PASSWORD`) diterbitkan otomatis sebagai aset rilis. Tidak ada build
lokal.
