# DomainMod — Fabric 1.21.11

Port lengkap **Forge 1.20.1 → Fabric 1.21.11** sekaligus menambahkan seluruh fitur yang belum lengkap dari versi sebelumnya.

## Fitur Lengkap yang Sudah Disertakan

1. **Tiga Domain Expansion + Automatic Block Rollback**
   - **Malevolent Shrine (Sukuna):** radius 22, durasi 20 detik, kuil merah-hitam otomatis, tebasan *Cleave/Dismantle* berkala tiap 10 tick, sinergi **Thermobaric Fuga**.
   - **Unlimited Void (Gojo):** radius 20, durasi 18 detik, kubah kosmik hitam-biru, efek *paralysis/stun* total (Slowness, Mining Fatigue, Darkness, Blindness, velocity lock) untuk musuh di dalam.
   - **Chimera Shadow Garden (Megumi):** radius 18, durasi 22 detik, hamparan bayangan cair obsidian & pilar bayangan. Memberi *Speed II*, *Regeneration II*, *Strength I* kepada caster & Mahoraga 1/4, memperlambat & menyerang musuh dengan bayangan, serta **memperpanjang durasi hidup Mahoraga 1/4**.
   - **Automatic Block Rollback:** menyimpan `BlockState` asli (skip tile-entity/bedrocks) dan mengembalikan terrain otomatis saat domain habis, pecah akibat clash, atau server berhenti (`SERVER_STOPPING`).

2. **Sistem Domain Clash**
   - Saat dua Domain saling tumpang tindih, terjadi benturan barrier (petir, kaca pecah, sonic boom, gelombang kejut).
   - Domain berdaya lebih rendah hancur & rollback otomatis; jika setara (Shrine vs Void), keduanya retak bersamaan!

3. **Boss Mahoraga + Animasi Muncul 3 Fase + Roda Dharma 8 Sudut**
   - **Animasi Muncul (90 tick / 4,5 detik):**
     - Fase 1 (tick 1–35): lingkaran ritual melebar di tanah (emas untuk Boss, ungu bayangan untuk Shikigami Megumi).
     - Fase 2 (tick 36–75): tubuh Mahoraga naik keluar dari bayangan tanah (*ease-out cubic*) dengan pose tangan terangkat & kepala mendongak.
     - Fase 3 (tick 76–90): Roda Dharma 8 sudut berputar liar lalu mengunci (*KACHINK!*), meledakkan gelombang kejut pendorong.
   - **Sistem Adaptasi 4 Tahap:** melacak kategori `melee`, `projectile`, `fire`, `explosion`, `magic`, dan `domain`.
     - Tahap 1–3: reduksi damage bertahap (Boss: 20% / 45% / 75%; versi 1/4 Megumi: 5% / 11.25% / 18.75%).
     - Tahap 4: Boss kebal penuh + heal 6 HP + **menembus efek/barrier Domain Expansion**; versi 1/4 reduksi 25% + heal 1.5 HP.
   - **BossBar khusus Boss Mahoraga** yang melacak HP serta jumlah jenis serangan yang sudah diadaptasi.
   - **Pedang Extermination** terpasang langsung pada lengan kanan model 3D.

4. **Fuga — "Open / 開"**
   - Tahan klik kanan 1,5–2,5 detik untuk mengisi *charge* panah api raksasa (`FugaArrowEntity`) dengan 3 lapis inti api bercahaya.
   - Jika ditembakkan atau meledak di dalam Domain Expansion mana pun, otomatis berubah menjadi **Domain Thermobaric Fuga** (radius 18, damage max 450, pilar api 24 blok).
   - Dilengkapi **Thermal Bypass (`hurtFugaBurst`)** yang menembus adaptasi api/ledakan Mahoraga agar tetap bisa mengeksekusi bos.

5. **Skill Megumi: Mahoraga (1/4 Kekuatan)**
   - Otomatis terbuka saat pemain mengalahkan **Bos Mahoraga** (bukan versi 1/4).
   - Status *unlock* tersimpan permanen di `<world>/domainmod_megumi_data.json` (tahan mati/respawn & restart server).
   - Klik kanan `Ten Shadows: Mahoraga (1/4 Power)` untuk memanggil shikigami sekutu dengan **1/4 HP (100), 1/4 ATK (6), 1/4 Armor (3), 1/4 Adaptasi**, skala `0.75F`, aura bayangan ungu, anti friendly-fire, ikut/teleport ke pemilik, & serang musuh pemilik.
   - **Shift + Klik Kanan** untuk menarik kembali (*dismiss*) ke bayangan.

## Perintah Testing (Command)

- `/domainmod status` — cek status unlock Megumi & jumlah domain aktif
- `/domainmod unlock <player>` — *(OP)* buka paksa skill Megumi
- `/domainmod reset <player>` — *(OP)* reset status unlock Megumi
- `/domainmod summonboss` — *(OP)* panggil Bos Mahoraga dengan animasi muncul
- `/domainmod clear` — *(OP)* hentikan & rollback paksa semua domain aktif

## Cara Build (.jar)

1. Ekstrak folder `domainmod-fabric-1.21.11`.
2. Pastikan **JDK 21** terpasang (`java -version`).
3. File `gradlew`/`gradlew.bat` tidak disertakan (unduh wrapper resmi sesuai versi Gradle lokal): jalankan `gradle wrapper --gradle-version 8.14` di folder proyek (atau impor langsung `build.gradle` ke IntelliJ IDEA), dan samakan versi `yarn_mappings`, `loader_version`, `loom_version`, dan `fabric_version` di `gradle.properties` dengan rekomendasi terbaru di https://fabricmc.net/develop/ untuk **1.21.11**.
   - Catatan Loom 1.14+: untuk 1.21.11 obfuscated gunakan `id 'net.fabricmc.fabric-loom-remap'` (sudah dipasang di `build.gradle`); jika menggunakan Loom 1.11–1.13, ganti menjadi `id 'fabric-loom'`.
4. Jalankan:
   ```bash
   ./gradlew build
   ```
   (Windows: `gradlew.bat build`)
5. File `.jar` jadi tersedia di `build/libs/domainmod-fabric-1.21.11-1.0.0.jar`. Salin ke folder `mods/` Minecraft Fabric 1.21.11 bersama **Fabric API**.

## Catatan Kompatibilitas Patch Mapping 1.21.11

Proyek ini disusun mengikuti perubahan API Fabric/Yarn 1.21.6–1.21.11 (`Identifier.of`, `RegistryKey` pada `Item.Settings`/`EntityType.Builder`, `WriteView`/`ReadView`, `ActionResult` pada `Item.use`, `TooltipDisplayComponent`, `EntityRenderState`, `OrderedRenderCommandQueue`, `RenderLayers`, `ModelTransform.origin`, `DustParticleEffect(int, float)`, dan `assets/domainmod/items/*.json`).

Jika build patch Yarn 1.21.11 Anda memakai varian nama minor yang berbeda, periksa 3 titik cepat ini:
- **`RenderLayers.lightning()`** di `MahoragaRenderer`, `MahoragaWheelLayer`, `FugaArrowRenderer` → jika belum pindah, gunakan `RenderLayer.getLightning()`.
- **`settings.spawnEgg(ModEntities.MAHORAGA)`** di `ModItems.java` → pada beberapa build pra-1.21.9 menggunakan `new SpawnEggItem(ModEntities.MAHORAGA, settings)`.
- **`queue.submitCustom(...)`** di renderer → periksa signature parameter lambda di IDE autocomplete jika Yarn patch mengubah urutan argumen `MatrixStack.Entry` dan `VertexConsumer`.
- **`src.hasPermissionLevel(2)`** di `DomainCommands.java` → pada build 1.21.11 yang sudah beralih ke sistem permission baru (`PermissionCheck` / `CommandManager.requirePermissionLevel`), sesuaikan pengecekan OP level 2 tersebut.
- **`world.isClient()`** → pada build Yarn yang masih memakai field, hapus tanda kurung menjadi `world.isClient`.
