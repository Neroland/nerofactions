package za.co.neroland.nerofactions.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerofactions.territory.Sector;

/**
 * The sector the receiving player stands in, for the sector panel: its holder, their own faction's influence and what
 * the ground does for them. No position and no other player.
 */
public record SectorSnapshot(boolean known, Side holder, Side own, Sector.Status status, boolean homeGround,
        boolean surcharge, boolean front) implements CustomPacketPayload {

    /** One faction in the panel; an empty name stands for nobody. */
    public record Side(String name, int colour, int influence) {
        public static final Side NOBODY = new Side("", 0xFFFFFF, 0);

        public boolean present() {
            return !name.isEmpty();
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeUtf(name, 256);
            buf.writeInt(colour);
            buf.writeVarInt(influence);
        }

        private static Side read(FriendlyByteBuf buf) {
            return new Side(buf.readUtf(256), buf.readInt(), buf.readVarInt());
        }
    }

    /** Outside every sector. */
    public static final SectorSnapshot NOWHERE =
            new SectorSnapshot(false, Side.NOBODY, Side.NOBODY, Sector.Status.OPEN, false, false, false);

    //? if >=1.20.5 {
    public static final Type<SectorSnapshot> TYPE = new Type<>(Identifier.parse("nerofactions:sector"));
    //?} else {
    /*public static final Type<SectorSnapshot> TYPE = new Type<>(Identifier.parse("nerofactions:sector"), SectorSnapshot.class);
    *///?}
    public static final StreamCodec<FriendlyByteBuf, SectorSnapshot> STREAM_CODEC = StreamCodec.of(
            SectorSnapshot::write, SectorSnapshot::read);

    @Override
    public Type<SectorSnapshot> type() {
        return TYPE;
    }

    private static void write(FriendlyByteBuf buf, SectorSnapshot snapshot) {
        buf.writeBoolean(snapshot.known);
        snapshot.holder.write(buf);
        snapshot.own.write(buf);
        buf.writeEnum(snapshot.status);
        buf.writeBoolean(snapshot.homeGround);
        buf.writeBoolean(snapshot.surcharge);
        buf.writeBoolean(snapshot.front);
    }

    private static SectorSnapshot read(FriendlyByteBuf buf) {
        return new SectorSnapshot(buf.readBoolean(), Side.read(buf), Side.read(buf),
                buf.readEnum(Sector.Status.class), buf.readBoolean(), buf.readBoolean(), buf.readBoolean());
    }
}
