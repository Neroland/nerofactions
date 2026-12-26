package za.co.neroland.nerofactions.client;

import java.util.EnumMap;
import java.util.Map;

//? if >=1.21.2 {
import net.minecraft.client.model.EntityModel;
//?}
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import za.co.neroland.nerofactions.content.faction.FactionGuard;
import za.co.neroland.nerofactions.content.faction.OutpostFaction;

/**
 * The Faction Guard's body: a visored helmet with a crest of its faction's own, plated suit, tabard and backpack, and
 * the faction's weapon (a bolt rifle or a maul). The cubes and every texture come from {@code tools/gen_territory.py};
 * only the motion is written here. Client only.
 */
//? if >=1.21.2 {
public final class GuardModel extends EntityModel<OutpostRenderers.Guard.State> {
//?} else {
/*public final class GuardModel extends net.minecraft.client.model.HierarchicalModel<FactionGuard> {
*///?}

    private static final float HALF_TURN = (float) Math.PI;

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart tabard;
    private final ModelPart rifle;
    private final ModelPart maul;
    private final Map<OutpostFaction, ModelPart> crests = new EnumMap<>(OutpostFaction.class);
    //? if <1.21.2 {
    /*private final ModelPart rootPart;

    @Override
    public ModelPart root() {
        return rootPart;
    }
    *///?}

    public GuardModel() {
        this(createBodyLayer().bakeRoot());
    }

    private GuardModel(ModelPart root) {
        //? if >=1.21.2 {
        super(root);
        //?} else {
        /*this.rootPart = root;
        *///?}
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.tabard = body.getChild("tabard");
        this.rifle = rightArm.getChild("rifle");
        this.maul = rightArm.getChild("maul");
        for (OutpostFaction faction : OutpostFaction.values()) {
            crests.put(faction, head.getChild("crest_" + faction.getSerializedName()));
        }
    }

    //? if >=1.21.2 {
    @Override
    public void setupAnim(OutpostRenderers.Guard.State state) {
        super.setupAnim(state);
        pose(state.faction, state.aggressive, state.swing, state.walkAnimationPos, state.walkAnimationSpeed,
                state.ageInTicks, state.yRot, state.xRot);
    }
    //?} else {
    /*@Override
    public void setupAnim(FactionGuard guard, float walk, float speed, float age, float yaw, float pitch) {
        root().getAllParts().forEach(ModelPart::resetPose);
        pose(guard.faction(), guard.isAggressive(), attackTime, walk, speed, age, yaw, pitch);
    }
    *///?}

    private void pose(OutpostFaction faction, boolean aggressive, float swing, float walk, float speed, float age,
            float yaw, float pitch) {
        boolean ranged = FactionGuard.ranged(faction);
        crests.forEach((owner, crest) -> crest.visible = owner == faction);
        rifle.visible = ranged;
        maul.visible = !ranged;

        head.yRot = yaw * HALF_TURN / 180F;
        head.xRot = pitch * HALF_TURN / 180F;
        float stride = Mth.cos(walk * 0.6662F) * Math.min(speed, 1F);
        rightLeg.xRot = stride * 1.2F;
        leftLeg.xRot = -stride * 1.2F;
        tabard.xRot = -Math.abs(stride) * 0.55F - 0.02F;
        float breath = Mth.sin(age * 0.067F) * 0.03F;
        rightArm.zRot = 0.06F + breath;
        leftArm.zRot = -0.06F - breath;

        if (ranged) {
            if (aggressive) {
                // Shouldered: the barrel follows the eyes, the left hand steadies it.
                rightArm.xRot = -HALF_TURN / 2F + head.xRot;
                rightArm.yRot = head.yRot - 0.1F;
                leftArm.xRot = -HALF_TURN / 2F + head.xRot + 0.1F;
                leftArm.yRot = head.yRot + 0.62F;
            } else {
                // At the ready, across the body.
                rightArm.xRot = -0.55F - stride * 0.15F;
                rightArm.yRot = -0.35F;
                leftArm.xRot = -0.95F + stride * 0.15F;
                leftArm.yRot = 0.5F;
            }
            return;
        }
        rightArm.xRot = aggressive ? -1.1F : -0.25F - stride * 0.4F;
        leftArm.xRot = aggressive ? -0.5F : stride * 0.9F;
        if (swing > 0F) {
            // A full overhead blow that lands halfway through.
            float blow = Mth.sin(swing * HALF_TURN);
            rightArm.xRot = -1.1F - 1.5F * blow + 1.9F * swing * blow;
            body.yRot = Mth.sin(Mth.sqrt(swing) * HALF_TURN * 2F) * 0.15F;
        }
    }

    // gen:begin (tools/gen_territory.py; do not edit by hand)
    static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-4F, -8F, -4F, 8F, 8F, 8F)
                .texOffs(106, 59).addBox(-4F, -6F, -5F, 8F, 3F, 1F)
                .texOffs(58, 67).addBox(-3F, -2F, -5F, 6F, 2F, 1F)
                .texOffs(0, 59).addBox(-5F, -6F, -2F, 1F, 4F, 4F)
                .texOffs(0, 59).addBox(4F, -6F, -2F, 1F, 4F, 4F),
                PartPose.offset(0F, 0F, 0F));
        head.addOrReplaceChild("crest_none", CubeListBuilder.create()
                .texOffs(10, 59).addBox(-1F, -9F, -3F, 2F, 1F, 6F),
                PartPose.offset(0F, 0F, 0F));
        head.addOrReplaceChild("crest_free_colonists", CubeListBuilder.create()
                .texOffs(16, 19).addBox(-7F, -8F, -7F, 14F, 1F, 14F)
                .texOffs(76, 35).addBox(-4F, -11F, -4F, 8F, 3F, 8F),
                PartPose.offset(0F, 0F, 0F));
        head.addOrReplaceChild("crest_miner_union", CubeListBuilder.create()
                .texOffs(12, 35).addBox(-1F, -10F, -5F, 2F, 2F, 10F)
                .texOffs(84, 59).addBox(-2F, -11F, -7F, 4F, 3F, 2F)
                .texOffs(36, 35).addBox(-5F, -8F, -5F, 10F, 1F, 10F),
                PartPose.offset(0F, 0F, 0F));
        head.addOrReplaceChild("crest_nero_corporation", CubeListBuilder.create()
                .texOffs(0, 35).addBox(-6F, -12F, -1F, 1F, 8F, 5F)
                .texOffs(0, 35).addBox(5F, -12F, -1F, 1F, 8F, 5F),
                PartPose.offset(0F, 0F, 0F));
        head.addOrReplaceChild("crest_salvagers", CubeListBuilder.create()
                .texOffs(60, 48).addBox(4F, -14F, 1F, 1F, 9F, 1F)
                .texOffs(72, 59).addBox(2F, -15F, 0F, 5F, 4F, 1F)
                .texOffs(96, 59).addBox(-4F, -9F, -6F, 3F, 3F, 2F),
                PartPose.offset(0F, 0F, 0F));
        head.addOrReplaceChild("crest_space_guild", CubeListBuilder.create()
                .texOffs(98, 19).addBox(-1F, -12F, -3F, 2F, 4F, 9F)
                .texOffs(46, 67).addBox(-1F, -10F, -5F, 2F, 2F, 2F),
                PartPose.offset(0F, 0F, 0F));
        head.addOrReplaceChild("crest_terraforming_authority", CubeListBuilder.create()
                .texOffs(60, 59).addBox(-5F, -3F, -7F, 3F, 3F, 3F)
                .texOffs(60, 59).addBox(2F, -3F, -7F, 3F, 3F, 3F)
                .texOffs(54, 67).addBox(-1F, -11F, -1F, 1F, 3F, 1F)
                .texOffs(0, 67).addBox(-4F, -12F, -2F, 4F, 1F, 3F)
                .texOffs(14, 67).addBox(0F, -13F, -1F, 3F, 1F, 3F),
                PartPose.offset(0F, 0F, 0F));
        head.addOrReplaceChild("crest_void_cult", CubeListBuilder.create()
                .texOffs(86, 48).addBox(-6F, -13F, -1F, 2F, 7F, 2F)
                .texOffs(86, 48).addBox(4F, -13F, -1F, 2F, 7F, 2F)
                .texOffs(72, 19).addBox(-6F, -13F, 4F, 12F, 12F, 1F),
                PartPose.offset(0F, 0F, 0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(80, 0).addBox(-4F, 0F, -2F, 8F, 12F, 4F)
                .texOffs(30, 59).addBox(-4F, 1F, -3F, 8F, 5F, 1F)
                .texOffs(94, 48).addBox(-5F, 9F, -3F, 10F, 2F, 6F)
                .texOffs(18, 48).addBox(-3F, 1F, 2F, 6F, 8F, 3F),
                PartPose.offset(0F, 0F, 0F));
        body.addOrReplaceChild("tabard", CubeListBuilder.create()
                .texOffs(108, 35).addBox(-4F, 0F, -1F, 9F, 10F, 1F),
                PartPose.offset(0F, 6F, -3F));
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(104, 0).addBox(-2F, -2F, -2F, 4F, 12F, 4F)
                .texOffs(36, 48).addBox(-4F, -4F, -3F, 6F, 4F, 6F)
                .texOffs(64, 48).addBox(-3F, 5F, -3F, 5F, 3F, 6F),
                PartPose.offset(-6F, 2F, 0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(104, 0).addBox(-2F, -2F, -2F, 4F, 12F, 4F)
                .texOffs(36, 48).addBox(-2F, -4F, -3F, 6F, 4F, 6F)
                .texOffs(64, 48).addBox(-2F, 5F, -3F, 5F, 3F, 6F),
                PartPose.offset(6F, 2F, 0F));
        rightArm.addOrReplaceChild("rifle", CubeListBuilder.create()
                .texOffs(38, 0).addBox(-1F, -7F, -4F, 2F, 14F, 3F)
                .texOffs(26, 59).addBox(0F, 7F, -4F, 1F, 6F, 1F)
                .texOffs(48, 59).addBox(-2F, -2F, -3F, 4F, 4F, 2F),
                PartPose.offset(0F, 9F, 0F));
        rightArm.addOrReplaceChild("maul", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1F, -1F, -14F, 1F, 1F, 18F)
                .texOffs(0, 48).addBox(-3F, -4F, -18F, 5F, 7F, 4F),
                PartPose.offset(0F, 9F, 0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 19).addBox(-2F, 0F, -2F, 4F, 12F, 4F)
                .texOffs(36, 67).addBox(-2F, 3F, -3F, 4F, 3F, 1F)
                .texOffs(26, 67).addBox(-2F, 9F, -3F, 4F, 3F, 1F),
                PartPose.offset(-2F, 12F, 0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(0, 19).addBox(-2F, 0F, -2F, 4F, 12F, 4F)
                .texOffs(36, 67).addBox(-2F, 3F, -3F, 4F, 3F, 1F)
                .texOffs(26, 67).addBox(-2F, 9F, -3F, 4F, 3F, 1F),
                PartPose.offset(2F, 12F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
    // gen:end
}
