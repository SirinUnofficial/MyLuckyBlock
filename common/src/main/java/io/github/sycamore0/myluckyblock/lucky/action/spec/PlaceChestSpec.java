package io.github.sycamore0.myluckyblock.lucky.action.spec;

import com.google.gson.annotations.SerializedName;

public class PlaceChestSpec {
    @SerializedName("loot_table_id")
    protected String lootTableId = "empty";

    @SerializedName("seed")
    protected long seed = 0L;

    @SerializedName("chest_id")
    protected String chestId = "minecraft:chest";

    @SerializedName("pos")
    protected PositionSpec pos = new PositionSpec();

    public String getLootTableId() {
        return lootTableId == null ? "empty" : lootTableId;
    }

    public PositionSpec getPos() {
        return pos == null ? PositionSpec.DEFAULT : pos;
    }

    public String getChestId() {
        return chestId == null ? "minecraft:chest" : chestId;
    }

    public long getSeed() {
        return seed;
    }
}
