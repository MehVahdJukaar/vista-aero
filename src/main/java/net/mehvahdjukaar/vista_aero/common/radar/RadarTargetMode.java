package net.mehvahdjukaar.vista_aero.common.radar;

import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.INamedIconOptions;
import com.simibubi.create.foundation.gui.AllIcons;
import net.mehvahdjukaar.vista_aero.client.VistaAeroIcons;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

public enum RadarTargetMode implements INamedIconOptions {

    ALL(VistaAeroIcons.RADAR_ALL, "all"),
    HOSTILE(VistaAeroIcons.RADAR_HOSTILE, "hostile"),
    PASSIVE(VistaAeroIcons.RADAR_PASSIVE, "passive"),
    PLAYERS(VistaAeroIcons.RADAR_PLAYERS, "players");

    private final AllIcons icon;
    private final String translationKey;

    RadarTargetMode(AllIcons icon, String name) {
        this.icon = icon;
        this.translationKey = "vista_aero.gui.radar.targets." + name;
    }

    @Override
    public AllIcons getIcon() {
        return icon;
    }

    @Override
    public String getTranslationKey() {
        return translationKey;
    }

    public boolean canSee(Entity e) {
        return switch (this) {
            case ALL -> true;
            case HOSTILE -> e instanceof Enemy;
            case PASSIVE -> e instanceof Mob && !(e instanceof Enemy);
            case PLAYERS -> e instanceof Player;
        };
    }


}
