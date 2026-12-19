package com.kedy;

import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.joml.Vector3f;

/**
 * Kediyi oluşturan tek bir blok (voksel) ve ona bağlı BlockDisplay entity'si.
 */
public class CatVoxel {
    private final float localX;
    private final float localY;
    private final float localZ;
    private final Material material;
    private final CatPart part;
    private BlockDisplay display;

    public CatVoxel(float localX, float localY, float localZ, Material material, CatPart part) {
        this.localX = localX;
        this.localY = localY;
        this.localZ = localZ;
        this.material = material;
        this.part = part;
    }

    public Vector3f getLocalPosition(float scale) {
        return new Vector3f(localX * scale, localY * scale, localZ * scale);
    }

    public Material getMaterial() {
        return material;
    }

    public CatPart getPart() {
        return part;
    }

    public BlockDisplay getDisplay() {
        return display;
    }

    public void setDisplay(BlockDisplay display) {
        this.display = display;
    }
}
