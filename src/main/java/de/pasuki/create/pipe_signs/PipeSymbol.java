package de.pasuki.create.pipe_signs;

import net.minecraft.util.StringRepresentable;

/** What the plate of an arrow sign shows: the flow arrow or one of the universal hazard symbols. */
public enum PipeSymbol implements StringRepresentable {
    ARROW("arrow"),
    RADIOACTIVE("radioactive"),
    BIOHAZARD("biohazard"),
    CORROSIVE("corrosive"),
    TOXIC("toxic"),
    FLAMMABLE("flammable"),
    EXPLOSIVE("explosive"),
    WARNING("warning"),
    VOLTAGE("voltage");

    private final String id;

    PipeSymbol(String id) {
        this.id = id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public String translationKey() {
        return "symbol." + CreatePipeSigns.MOD_ID + "." + id;
    }

    public PipeSymbol next(boolean backwards) {
        PipeSymbol[] all = values();
        return all[(ordinal() + (backwards ? all.length - 1 : 1)) % all.length];
    }
}
