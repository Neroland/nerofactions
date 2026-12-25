package za.co.neroland.nerofactions.client;

//? if >=1.21.11 {
import net.minecraft.client.model.npc.VillagerModel;
//?} else {
/*import net.minecraft.client.model.VillagerModel;
*///?}
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
//? if >=1.21.2 {
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
//?}
import net.minecraft.resources.Identifier;
import za.co.neroland.nerofactions.content.faction.FactionEnvoy;
import za.co.neroland.nerofactions.content.faction.FactionGuard;
import za.co.neroland.nerofactions.content.faction.OutpostFaction;

public final class OutpostRenderers {
    private OutpostRenderers() {
    }

    private static Identifier texture(OutpostFaction faction, String role) {
        if (faction == OutpostFaction.NONE && role.equals("envoy")) {
            return Identifier.withDefaultNamespace("textures/entity/villager/villager.png");
        }
        return Identifier.fromNamespaceAndPath("nerofactions",
                "textures/entity/outpost/" + faction.getSerializedName() + "_" + role + ".png");
    }

    //? if >=1.21.2 {
    public static final class Envoy extends MobRenderer<FactionEnvoy, Envoy.State, VillagerModel> {
        public Envoy(EntityRendererProvider.Context context) {
            super(context, new VillagerModel(context.bakeLayer(ModelLayers.VILLAGER)), 0.45F);
        }

        public static final class State extends VillagerRenderState {
            private OutpostFaction faction = OutpostFaction.NONE;
        }

        @Override public State createRenderState() { return new State(); }

        @Override
        public void extractRenderState(FactionEnvoy envoy, State state, float partialTick) {
            super.extractRenderState(envoy, state, partialTick);
            state.faction = envoy.faction();
        }

        @Override public Identifier getTextureLocation(State state) { return texture(state.faction, "envoy"); }
    }

    /** The Guard's own body ({@link GuardModel}) in its faction's uniform. */
    public static final class Guard extends MobRenderer<FactionGuard, Guard.State, GuardModel> {
        public Guard(EntityRendererProvider.Context context) {
            super(context, new GuardModel(), 0.5F);
        }

        public static final class State extends LivingEntityRenderState {
            OutpostFaction faction = OutpostFaction.NONE;
            boolean aggressive;
            float swing;
        }

        @Override public State createRenderState() { return new State(); }

        @Override
        public void extractRenderState(FactionGuard guard, State state, float partialTick) {
            super.extractRenderState(guard, state, partialTick);
            state.faction = guard.faction();
            state.aggressive = guard.isAggressive();
            //? if >=26.3 {
            state.swing = guard.getSwingAnimation(partialTick);
            //?} else {
            /*state.swing = guard.getAttackAnim(partialTick);
            *///?}
        }

        @Override public Identifier getTextureLocation(State state) { return texture(state.faction, "guard"); }
    }
    //?} else {
    /*public static final class Envoy extends MobRenderer<FactionEnvoy, VillagerModel<FactionEnvoy>> {
        public Envoy(EntityRendererProvider.Context context) {
            super(context, new VillagerModel<>(context.bakeLayer(ModelLayers.VILLAGER)), 0.45F);
        }

        @Override public Identifier getTextureLocation(FactionEnvoy envoy) { return texture(envoy.faction(), "envoy"); }
    }

    // The Guard's own body (GuardModel) in its faction's uniform.
    public static final class Guard extends MobRenderer<FactionGuard, GuardModel> {
        public Guard(EntityRendererProvider.Context context) {
            super(context, new GuardModel(), 0.5F);
        }

        @Override public Identifier getTextureLocation(FactionGuard guard) { return texture(guard.faction(), "guard"); }
    }
    *///?}
}
