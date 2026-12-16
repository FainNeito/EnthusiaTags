package org.enthusia.tags.cosmetics;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class CosmeticsMenuHolder implements InventoryHolder {
    private final CosmeticsService cosmeticsService;
    private final String category;
    private final int page;
    private final boolean preview;
    private final boolean samplesOnly;
    private Inventory inventory;
    private final java.util.Map<Integer, CosmeticDefinition> samples = new java.util.HashMap<>();

    void bindSample(int slot, CosmeticDefinition definition) { samples.put(slot, definition); }
    CosmeticDefinition sampleAt(int slot) { return samples.get(slot); }

    public CosmeticsMenuHolder(CosmeticsService service,String category) { this(service,category,0,false); }
    public CosmeticsMenuHolder(CosmeticsService cosmeticsService, String category, int page, boolean preview) {
        this(cosmeticsService, category, page, preview, false);
    }
    CosmeticsMenuHolder(CosmeticsService cosmeticsService, String category, int page,
                        boolean preview, boolean samplesOnly) {
        this.samplesOnly = samplesOnly;
        this.cosmeticsService = cosmeticsService;
        this.category = category;
        this.page = Math.max(0, page);
        this.preview = preview;
    }

    public CosmeticsService getCosmeticsService() { return cosmeticsService; }
    public String getCategory() { return category; }
    public int getPage() { return page; }
    public boolean isPreview() { return preview; }
    boolean samplesOnly() { return samplesOnly; }
    public void setInventory(Inventory inventory) { this.inventory = inventory; }

    @Override
    public Inventory getInventory() { return inventory; }
}
