package com.kedy;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Sarı renk geçişli, oyuncudan 4 kat büyük (~7.2 blok boyunda),
 * etrafında cilveli hareketler yapan BlockDisplay kedi.
 */
public class GiantCat {

    private enum Pose {
        ORBIT,      // Etrafında sekerek dolanma
        WINK_POSE,  // Durup kafayı eğerek cilveli bakış + kalp patlaması
        SPIN,       // Mutlu 360 derece dönüş
        POUNCE      // Hafifçe eğilip oyuncuya doğru zıplayıp geri kaçma
    }

    private final Player owner;
    private final float voxelScale;
    private final double orbitRadius;
    private final double orbitSpeed;
    private final boolean particlesEnabled;
    private final boolean soundsEnabled;

    private final List<CatVoxel> voxels = new ArrayList<>();
    private final Map<CatPart, Vector3f> pivots = new EnumMap<>(CatPart.class);
    private final Map<CatPart, Quaternionf> partRotations = new EnumMap<>(CatPart.class);

    private double angle = 0.0;
    private int ticks = 0;
    private Pose currentPose = Pose.ORBIT;
    private int poseTicks = 0;
    private int poseDuration = 90;
    private double spinAccumulated = 0.0;

    private Location currentRoot;
    private float currentYaw = 0.0f;
    private boolean alive = true;

    public GiantCat(Player owner, float voxelScale, double orbitRadius, double orbitSpeed,
                    boolean particlesEnabled, boolean soundsEnabled) {
        this.owner = owner;
        this.voxelScale = voxelScale;
        this.orbitRadius = orbitRadius;
        this.orbitSpeed = orbitSpeed;
        this.particlesEnabled = particlesEnabled;
        this.soundsEnabled = soundsEnabled;

        initPivots();
        buildGradientCatModel();
        spawnDisplays();
    }

    /**
     * Her parçanın dönüş merkezini (pivot) yerel voksel biriminde tanımlar.
     * Yerel koordinat: (0,0,0) = yer hizasında gövde merkezi, +Z = ileri (yüz yönü), +Y = yukarı.
     */
    private void initPivots() {
        pivots.put(CatPart.BODY, new Vector3f(0f, 6.0f, 0f));
        pivots.put(CatPart.HEAD, new Vector3f(0f, 9.0f, 3.8f));

        pivots.put(CatPart.LEG_FL, new Vector3f(-1.8f, 4.0f, 3.0f));
        pivots.put(CatPart.LEG_FR, new Vector3f(1.8f, 4.0f, 3.0f));
        pivots.put(CatPart.LEG_BL, new Vector3f(-1.8f, 4.0f, -3.0f));
        pivots.put(CatPart.LEG_BR, new Vector3f(1.8f, 4.0f, -3.0f));

        pivots.put(CatPart.TAIL_1, new Vector3f(0f, 7.0f, -4.5f));
        pivots.put(CatPart.TAIL_2, new Vector3f(0f, 8.0f, -5.3f));
        pivots.put(CatPart.TAIL_3, new Vector3f(0f, 9.0f, -5.9f));
        pivots.put(CatPart.TAIL_4, new Vector3f(0f, 10.0f, -6.2f));
        pivots.put(CatPart.TAIL_5, new Vector3f(0f, 11.0f, -6.1f));

        for (CatPart part : CatPart.values()) {
            partRotations.put(part, new Quaternionf());
        }
    }

    /**
     * Alttan üste ve arkadan öne doğru sarı renk geçişli (gradient) kedi modeli.
     * Toplam yükseklik: 16 voksel (16 * 0.45 = 7.2 blok -> oyuncu boyunun tam 4 katı).
     */
    private void buildGradientCatModel() {
        // --- BACAKLAR (y: 0.5 .. 3.5) ---
        addLeg(-2.0f, 3.0f, CatPart.LEG_FL);
        addLeg(2.0f, 3.0f, CatPart.LEG_FR);
        addLeg(-2.0f, -3.0f, CatPart.LEG_BL);
        addLeg(2.0f, -3.0f, CatPart.LEG_BR);

        // --- GÖVDE (x: -2.5..2.5, y: 4.5..8.5, z: -4..4) ---
        for (int xi = -2; xi <= 2; xi++) {
            for (int yi = 0; yi < 5; yi++) {
                float y = 4.5f + yi;
                for (int zi = -4; zi <= 4; zi++) {
                    // Köşeleri hafif yuvarla ki daha tatlı görünsün
                    if (Math.abs(xi) == 2 && (yi == 0 || yi == 4) && Math.abs(zi) == 4) {
                        continue;
                    }
                    // İçi boşalt (performans için görünmeyen iç blokları ekleme)
                    boolean isSurface = (Math.abs(xi) == 2 || yi == 0 || yi == 4 || Math.abs(zi) == 4);
                    if (!isSurface) {
                        continue;
                    }

                    Material mat = pickBodyGradient(xi, yi, zi);
                    voxels.add(new CatVoxel(xi, y, zi, mat, CatPart.BODY));
                }
            }
        }

        // Tatlı pembe / altın yaka (boyun çevresinde küçük vurgu)
        voxels.add(new CatVoxel(-1f, 8.2f, 4.2f, Material.PINK_CONCRETE, CatPart.BODY));
        voxels.add(new CatVoxel(0f, 8.1f, 4.35f, Material.GOLD_BLOCK, CatPart.BODY));
        voxels.add(new CatVoxel(1f, 8.2f, 4.2f, Material.PINK_CONCRETE, CatPart.BODY));

        // --- KAFA (x: -3..3, y: 9.5..13.5, z: 2.5..7.5) ---
        for (int xi = -3; xi <= 3; xi++) {
            for (int yi = 0; yi < 5; yi++) {
                float y = 9.5f + yi;
                for (int zi = 3; zi <= 7; zi++) {
                    // Köşeleri yumuşat
                    if (Math.abs(xi) == 3 && (yi == 0 || yi == 4) && (zi == 3 || zi == 7)) {
                        continue;
                    }
                    boolean isSurface = (Math.abs(xi) == 3 || yi == 0 || yi == 4 || zi == 3 || zi == 7);
                    if (!isSurface) {
                        continue;
                    }

                    Material mat = pickHeadGradient(xi, yi, zi);
                    voxels.add(new CatVoxel(xi, y, zi, mat, CatPart.HEAD));
                }
            }
        }

        // --- YÜZ DETAYLARI (z = 7.12 -> hafif önde kabartma) ---
        // İri ve parlak gözler
        voxels.add(new CatVoxel(-1.55f, 11.7f, 7.12f, Material.BLACK_CONCRETE, CatPart.HEAD));
        voxels.add(new CatVoxel(-1.85f, 12.05f, 7.18f, Material.WHITE_CONCRETE, CatPart.HEAD)); // Sol göz parıltısı
        voxels.add(new CatVoxel(1.55f, 11.7f, 7.12f, Material.BLACK_CONCRETE, CatPart.HEAD));
        voxels.add(new CatVoxel(1.25f, 12.05f, 7.18f, Material.WHITE_CONCRETE, CatPart.HEAD));  // Sağ göz parıltısı

        // Tatlı pembe burun
        voxels.add(new CatVoxel(0f, 10.9f, 7.22f, Material.PINK_CONCRETE, CatPart.HEAD));

        // Cilveli allıklı yanaklar
        voxels.add(new CatVoxel(-2.45f, 10.75f, 7.12f, Material.PINK_WOOL, CatPart.HEAD));
        voxels.add(new CatVoxel(2.45f, 10.75f, 7.12f, Material.PINK_WOOL, CatPart.HEAD));

        // Küçük krem burun çevresi (ağız)
        voxels.add(new CatVoxel(-0.7f, 10.15f, 7.15f, Material.END_STONE, CatPart.HEAD));
        voxels.add(new CatVoxel(0.7f, 10.15f, 7.15f, Material.END_STONE, CatPart.HEAD));

        // --- KULAKLAR (y: 14.5 .. 15.5 -> toplam yükseklik tam 16 voksel!) ---
        // Sol kulak
        voxels.add(new CatVoxel(-2.2f, 14.5f, 4.8f, Material.YELLOW_CONCRETE, CatPart.HEAD));
        voxels.add(new CatVoxel(-1.5f, 14.5f, 4.8f, Material.PINK_CONCRETE, CatPart.HEAD));
        voxels.add(new CatVoxel(-2.0f, 15.5f, 4.8f, Material.HONEYCOMB_BLOCK, CatPart.HEAD));

        // Sağ kulak
        voxels.add(new CatVoxel(2.2f, 14.5f, 4.8f, Material.YELLOW_CONCRETE, CatPart.HEAD));
        voxels.add(new CatVoxel(1.5f, 14.5f, 4.8f, Material.PINK_CONCRETE, CatPart.HEAD));
        voxels.add(new CatVoxel(2.0f, 15.5f, 4.8f, Material.HONEYCOMB_BLOCK, CatPart.HEAD));

        // --- KUYRUK (5 segmentli sarı geçişli kıvrımlı kuyruk) ---
        voxels.add(new CatVoxel(0f, 7.0f, -4.8f, Material.YELLOW_CONCRETE, CatPart.TAIL_1));
        voxels.add(new CatVoxel(0f, 8.0f, -5.5f, Material.YELLOW_TERRACOTTA, CatPart.TAIL_2));
        voxels.add(new CatVoxel(0f, 9.0f, -6.1f, Material.GOLD_BLOCK, CatPart.TAIL_3));
        voxels.add(new CatVoxel(0f, 10.0f, -6.3f, Material.HONEYCOMB_BLOCK, CatPart.TAIL_4));
        voxels.add(new CatVoxel(0f, 11.0f, -6.1f, Material.OCHRE_FROGLIGHT, CatPart.TAIL_5)); // Parlayan kuyruk ucu!
    }

    private void addLeg(float cx, float cz, CatPart part) {
        // 4 blok yüksekliğinde, aşağıdan yukarı koyu bal/altından açık sarıya geçişli bacak
        for (int yi = 0; yi < 4; yi++) {
            float y = 0.5f + yi;
            Material mat;
            if (yi == 0) {
                mat = Material.END_STONE;         // Tatlı krem çorap pati
            } else if (yi == 1) {
                mat = Material.HONEYCOMB_BLOCK;   // Bal sarısı
            } else if (yi == 2) {
                mat = Material.YELLOW_TERRACOTTA; // Sıcak okr sarısı
            } else {
                mat = Material.YELLOW_CONCRETE;   // Parlak sarı
            }
            voxels.add(new CatVoxel(cx - 0.35f, y, cz - 0.35f, mat, part));
            voxels.add(new CatVoxel(cx + 0.35f, y, cz + 0.35f, mat, part));
        }
    }

    /**
     * Gövde için sarı renk geçişi:
     * Alt -> Sıcak altın/bal, Orta -> Canlı sarı, Üst/Ön -> Krem sarı.
     */
    private Material pickBodyGradient(int xi, int yi, int zi) {
        float t = (yi / 4.0f) * 0.65f + ((zi + 4) / 8.0f) * 0.35f;
        // Sırtında hafif çizgili tekir deseni (sarı tonlarda)
        boolean stripe = (yi == 4 && (zi == -2 || zi == 1));
        if (stripe) {
            return Material.HONEYCOMB_BLOCK;
        }
        if (t < 0.22f) {
            return Material.GOLD_BLOCK;
        } else if (t < 0.42f) {
            return Material.YELLOW_TERRACOTTA;
        } else if (t < 0.65f) {
            return Material.YELLOW_CONCRETE;
        } else if (t < 0.82f) {
            return Material.YELLOW_WOOL;
        } else {
            return Material.STRIPPED_BAMBOO_BLOCK;
        }
    }

    /**
     * Kafa için sarı renk geçişi:
     * Çene/Alt -> Parlak sarı, Yanak/Orta -> Yumuşak sarı, Tepe/Alın -> Açık krem sarı & parlak vurgu.
     */
    private Material pickHeadGradient(int xi, int yi, int zi) {
        float t = (yi / 4.0f) * 0.7f + ((zi - 3) / 4.0f) * 0.3f;
        // Alında tatlı açık sarı parlama
        if (zi == 7 && yi == 3 && Math.abs(xi) <= 1) {
            return Material.OCHRE_FROGLIGHT;
        }
        if (t < 0.25f) {
            return Material.YELLOW_CONCRETE;
        } else if (t < 0.50f) {
            return Material.YELLOW_WOOL;
        } else if (t < 0.72f) {
            return Material.STRIPPED_BAMBOO_BLOCK;
        } else if (t < 0.88f) {
            return Material.SMOOTH_SANDSTONE;
        } else {
            return Material.END_STONE;
        }
    }

    private void spawnDisplays() {
        Location pLoc = owner.getLocation();
        World world = pLoc.getWorld();
        if (world == null) {
            return;
        }

        this.currentRoot = pLoc.clone().add(orbitRadius, 0.0, 0.0);
        this.currentRoot.setYaw(0f);
        this.currentRoot.setPitch(0f);

        for (CatVoxel voxel : voxels) {
            BlockDisplay display = world.spawn(currentRoot, BlockDisplay.class, bd -> {
                bd.setBlock(voxel.getMaterial().createBlockData());
                bd.setPersistent(false);
                bd.setShadowRadius(0.0f);
                bd.setShadowStrength(0.0f);
                bd.setBrightness(new Display.Brightness(15, 15));
                bd.setTeleportDuration(2);
                bd.setInterpolationDuration(2);
                bd.setInterpolationDelay(0);
                bd.setViewRange(1.5f);
            });
            voxel.setDisplay(display);
        }

        if (soundsEnabled) {
            world.playSound(currentRoot, Sound.ENTITY_CAT_PURREOW, 1.0f, 1.05f);
        }
        if (particlesEnabled) {
            world.spawnParticle(Particle.HEART, currentRoot.clone().add(0, 4.5, 0), 8, 1.8, 1.2, 1.8, 0.05);
            world.spawnParticle(Particle.WAX_ON, currentRoot.clone().add(0, 3.0, 0), 20, 2.0, 2.0, 2.0, 0.1);
        }
    }

    /**
     * Her 2 tick'te bir çağrılır. Pozisyon ve cilveli animasyonları günceller.
     */
    public void tick() {
        if (!alive || !owner.isOnline()) {
            return;
        }

        Location pLoc = owner.getLocation();
        World world = pLoc.getWorld();
        if (world == null || currentRoot == null || !world.equals(currentRoot.getWorld())) {
            // Oyuncu dünya değiştirirse kediyi yanına taşı
            if (world != null) {
                remove();
                alive = true;
                spawnDisplays();
            }
            return;
        }

        ticks += 2;
        poseTicks += 2;

        // Poz geçişleri
        if (poseTicks >= poseDuration) {
            switchPose(world);
        }

        // Animasyon parametreleri
        double time = ticks * 0.16;
        double dynamicRadius = orbitRadius + Math.sin(time * 0.55) * 0.7;
        double bobY = 0.0;
        float bodyPitch = 0.0f;
        float bodyRoll = 0.0f;
        float headYaw = 0.0f;
        float headPitch = 0.0f;
        float headRoll = 0.0f;
        float legSwing = 0.0f;
        float tailSpeed = 1.6f;
        float tailAmp = 0.35f;

        switch (currentPose) {
            case ORBIT -> {
                angle += orbitSpeed * 2.0;
                // Sekerek yürüme (playful bounce)
                bobY = Math.abs(Math.sin(time * 1.4)) * 0.65;
                legSwing = (float) Math.sin(time * 1.4) * 0.48f;
                bodyPitch = (float) Math.sin(time * 1.4) * 0.06f;
                bodyRoll = (float) Math.sin(time * 0.7) * 0.07f;
                // Cilveli kafa eğme
                headRoll = (float) Math.sin(time * 0.8) * 0.24f;
                headPitch = (float) Math.sin(time * 0.6) * 0.08f;
                headYaw = (float) Math.sin(time * 0.5) * 0.25f;
            }
            case WINK_POSE -> {
                // Durur, oyuncuya bakar, kafasını iyice eğip hızlı kuyruk sallar
                bobY = Math.sin(time * 1.2) * 0.18;
                headRoll = 0.36f * (float) Math.sin(poseTicks * 0.12);
                headPitch = -0.10f;
                tailSpeed = 3.2f;
                tailAmp = 0.52f;
                if (particlesEnabled && poseTicks % 10 == 0) {
                    world.spawnParticle(Particle.HEART,
                            currentRoot.clone().add(0, 6.2 * (voxelScale / 0.45), 0),
                            3, 1.2, 0.7, 1.2, 0.02);
                }
            }
            case SPIN -> {
                // Kendi etrafında mutlu 360° dönüş + zıplama
                spinAccumulated += 0.32;
                bobY = Math.abs(Math.sin(poseTicks * 0.22)) * 1.15;
                legSwing = (float) Math.sin(poseTicks * 0.4) * 0.35f;
                tailSpeed = 3.5f;
                tailAmp = 0.55f;
                headRoll = 0.22f;
                if (particlesEnabled && poseTicks % 6 == 0) {
                    world.spawnParticle(Particle.WAX_ON,
                            currentRoot.clone().add(0, 3.0, 0),
                            6, 1.8, 1.5, 1.8, 0.05);
                }
            }
            case POUNCE -> {
                // Oyuncuya doğru hafifçe eğilip minik sıçrama ve geri çekilme
                float phase = (float) poseTicks / poseDuration;
                if (phase < 0.35f) {
                    // Çömelip hazırlanma
                    bobY = -0.35 * (phase / 0.35f);
                    bodyPitch = 0.18f * (phase / 0.35f);
                    headPitch = -0.18f;
                    tailSpeed = 4.0f;
                    tailAmp = 0.48f;
                } else if (phase < 0.70f) {
                    // Tatlı zıplama
                    float jumpT = (phase - 0.35f) / 0.35f;
                    bobY = Math.sin(jumpT * Math.PI) * 1.45;
                    dynamicRadius = orbitRadius - Math.sin(jumpT * Math.PI) * 1.3;
                    bodyPitch = (float) (-0.12 * Math.sin(jumpT * Math.PI));
                    legSwing = 0.55f;
                } else {
                    // Nazik iniş
                    bobY = Math.abs(Math.sin(time * 1.5)) * 0.25;
                }
            }
        }

        // Hedef konum (oyuncunun etrafında çember üzerinde)
        double targetX = pLoc.getX() + Math.cos(angle) * dynamicRadius;
        double targetZ = pLoc.getZ() + Math.sin(angle) * dynamicRadius;
        double targetY = pLoc.getY() + bobY;

        currentRoot.setX(targetX);
        currentRoot.setY(targetY);
        currentRoot.setZ(targetZ);
        currentRoot.setYaw(0f);
        currentRoot.setPitch(0f);

        // Oyuncuya doğru bakış açısı (yaw)
        double dx = pLoc.getX() - targetX;
        double dz = pLoc.getZ() - targetZ;
        float lookAtPlayerYaw = (float) Math.atan2(dx, dz);

        if (currentPose == Pose.ORBIT) {
            // Hareket yönü ile oyuncuya bakış arasında tatlı bir karışım
            float tangentYaw = (float) Math.atan2(-Math.sin(angle), Math.cos(angle));
            currentYaw = lerpAngle(tangentYaw, lookAtPlayerYaw, 0.58f);
        } else if (currentPose == Pose.SPIN) {
            currentYaw = lookAtPlayerYaw + (float) spinAccumulated;
        } else {
            currentYaw = lookAtPlayerYaw;
        }

        // Kök dönüş (yaw + hafif gövde salınımı)
        Quaternionf rootRot = new Quaternionf()
                .rotateY(currentYaw)
                .rotateX(bodyPitch)
                .rotateZ(bodyRoll);

        // Parça rotasyonlarını güncelle
        partRotations.get(CatPart.BODY).identity();
        partRotations.get(CatPart.HEAD).identity()
                .rotateY(headYaw)
                .rotateZ(headRoll)
                .rotateX(headPitch);

        partRotations.get(CatPart.LEG_FL).identity().rotateX(legSwing);
        partRotations.get(CatPart.LEG_BR).identity().rotateX(legSwing);
        partRotations.get(CatPart.LEG_FR).identity().rotateX(-legSwing);
        partRotations.get(CatPart.LEG_BL).identity().rotateX(-legSwing);

        // S-dalgalı kuyruk sallama
        float tBase = (float) (time * tailSpeed);
        partRotations.get(CatPart.TAIL_1).identity().rotateZ((float) Math.sin(tBase) * tailAmp * 0.6f);
        partRotations.get(CatPart.TAIL_2).identity().rotateZ((float) Math.sin(tBase - 0.55f) * tailAmp * 0.85f);
        partRotations.get(CatPart.TAIL_3).identity().rotateZ((float) Math.sin(tBase - 1.1f) * tailAmp * 1.05f);
        partRotations.get(CatPart.TAIL_4).identity().rotateZ((float) Math.sin(tBase - 1.65f) * tailAmp * 1.25f);
        partRotations.get(CatPart.TAIL_5).identity().rotateZ((float) Math.sin(tBase - 2.2f) * tailAmp * 1.45f);

        // Tüm voksel entity'lerini güncelle
        Vector3f scaleVec = new Vector3f(voxelScale, voxelScale, voxelScale);
        Vector3f halfUnit = new Vector3f(0.5f * voxelScale, 0.5f * voxelScale, 0.5f * voxelScale);
        Quaternionf identity = new Quaternionf();

        for (CatVoxel voxel : voxels) {
            BlockDisplay bd = voxel.getDisplay();
            if (bd == null || bd.isDead()) {
                continue;
            }

            bd.teleport(currentRoot);

            CatPart part = voxel.getPart();
            Vector3f pivot = new Vector3f(pivots.get(part)).mul(voxelScale);
            Quaternionf partRot = partRotations.get(part);

            Vector3f rel = voxel.getLocalPosition(voxelScale).sub(pivot);
            partRot.transform(rel);
            rel.add(pivot);
            rootRot.transform(rel);

            Quaternionf finalRot = new Quaternionf(rootRot).mul(partRot);
            Vector3f rotatedHalf = new Vector3f(halfUnit);
            finalRot.transform(rotatedHalf);

            Vector3f translation = rel.sub(rotatedHalf);

            bd.setInterpolationDelay(0);
            bd.setTransformation(new Transformation(translation, finalRot, scaleVec, identity));
        }

        // Ara sıra tatlı mırlama/parıltı
        if (particlesEnabled && ticks % 16 == 0) {
            Location glowLoc = currentRoot.clone().add(
                    (Math.random() - 0.5) * 3.0,
                    2.0 + Math.random() * 4.5,
                    (Math.random() - 0.5) * 3.0
            );
            world.spawnParticle(Particle.END_ROD, glowLoc, 1, 0.1, 0.1, 0.1, 0.01);
        }
        if (soundsEnabled && ticks % 140 == 0) {
            world.playSound(currentRoot, Sound.ENTITY_CAT_PURR, 0.7f, 1.15f);
        }
    }

    private void switchPose(World world) {
        poseTicks = 0;
        spinAccumulated = 0.0;

        if (currentPose != Pose.ORBIT) {
            currentPose = Pose.ORBIT;
            poseDuration = 80 + (int) (Math.random() * 60);
            return;
        }

        double roll = Math.random();
        if (roll < 0.40) {
            currentPose = Pose.WINK_POSE;
            poseDuration = 46;
            if (soundsEnabled) {
                world.playSound(currentRoot, Sound.ENTITY_CAT_AMBIENT, 0.85f, 1.25f);
            }
        } else if (roll < 0.72) {
            currentPose = Pose.SPIN;
            poseDuration = 40;
            if (soundsEnabled) {
                world.playSound(currentRoot, Sound.ENTITY_CAT_PURREOW, 0.9f, 1.3f);
            }
        } else {
            currentPose = Pose.POUNCE;
            poseDuration = 50;
            if (particlesEnabled) {
                world.spawnParticle(Particle.HEART,
                        currentRoot.clone().add(0, 5.0, 0),
                        4, 1.0, 0.6, 1.0, 0.02);
            }
        }
    }

    private float lerpAngle(float a, float b, float t) {
        float diff = b - a;
        while (diff < -Math.PI) diff += (float) (2.0 * Math.PI);
        while (diff > Math.PI) diff -= (float) (2.0 * Math.PI);
        return a + diff * t;
    }

    public void remove() {
        alive = false;
        for (CatVoxel voxel : voxels) {
            BlockDisplay bd = voxel.getDisplay();
            if (bd != null && !bd.isDead()) {
                bd.remove();
            }
            voxel.setDisplay(null);
        }
    }

    public boolean isAlive() {
        return alive;
    }
}
