package net.mehvahdjukaar.vista_aero.network;

import net.mehvahdjukaar.moonlight.api.platform.network.NetworkHelper;

public class ModNetwork {

    public static void init() {
        NetworkHelper.addNetworkRegistration(ModNetwork::registerMessages, 1);
    }

    private static void registerMessages(NetworkHelper.RegisterMessagesEvent event) {
        event.registerServerBound(ServerBoundLinkCablePacket.CODEC);
        event.registerServerBound(ServerBoundProjectorValueSettingsPacket.CODEC);
        event.registerServerBound(ServerBoundTurnTabletDialPacket.CODEC);
    }
}
