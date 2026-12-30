package net.mehvahdjukaar.vista_aero.mixins.compat;


import net.mehvahdjukaar.supplementaries.common.block.tiles.SpeakerBlockTile;
import net.mehvahdjukaar.vista_aero.integration.supplementaries.ISpeakerWithDiaphragm;
import net.mehvahdjukaar.vista_aero.integration.supplementaries.SpeakerDiaphragm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(SpeakerBlockTile.class)
public class CompatSpeakerBlockTileMixin implements ISpeakerWithDiaphragm {


    @Unique
    private final SpeakerDiaphragm vista_aero$diaphragm = new SpeakerDiaphragm();


    @Override
    public SpeakerDiaphragm vista_aero$getDiaphragm() {
        return vista_aero$diaphragm;
    }
}
