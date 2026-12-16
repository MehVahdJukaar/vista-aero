package net.mehvahdjukaar.vista_aero.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;

public class VideoCameraModel {

    public static LayerDefinition createMesh() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition legs = partdefinition.addOrReplaceChild("legs", CubeListBuilder.create(),
                PartPose.ZERO);

        legs.addOrReplaceChild("legs_visual", CubeListBuilder.create()
                        .texOffs(0, 36).addBox(5.0F, -4.0F, -2.0F, 2.0F, 10.0F, 4.0F)
                        .texOffs(12, 36).addBox(-7.0F, -4.0F, -2.0F, 2.0F, 10.0F, 4.0F),
                PartPose.ZERO);

        PartDefinition pivot = legs.addOrReplaceChild("head_pivot", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, -0.1745F, 0.0F, 0.0F));

        PartDefinition head = pivot.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0, 1, 0));

        head.addOrReplaceChild("back", CubeListBuilder.create()
                        .texOffs(34, 16)
                        .addBox(-5.0F, -7.0F, -6.0F, 10.0F, 11.0F, 2.0F),
                PartPose.ZERO);
        head.addOrReplaceChild("bellows", CubeListBuilder.create()
                        .texOffs(0, 16)
                        .addBox(-5.0F, -6.0F, -4.0F, 10.0F, 10.0F, 7.0F),
                PartPose.ZERO);
        head.addOrReplaceChild("front", CubeListBuilder.create()
                        .texOffs(34, 29)
                        .addBox(-5.0F, -6.0F, 3.0F, 10.0F, 10.0F, 2.0F),
                PartPose.ZERO);
        head.addOrReplaceChild("flash", CubeListBuilder.create()
                        .texOffs(0, 50)
                        .addBox(-2.0F, -8.0F, 3.0F, 4.0F, 2.0F, 2.0F),
                PartPose.ZERO);

        PartDefinition emptyLens = head.addOrReplaceChild("empty_lens", CubeListBuilder.create(), PartPose.ZERO);

        emptyLens.addOrReplaceChild("bearing_top", CubeListBuilder.create()
                        .texOffs(12, 50)
                        .addBox(-3.0F, -4.0F, 5.0F, 6.0F, 1.0F, 1.0F),
                PartPose.ZERO);
        emptyLens.addOrReplaceChild("bearing_bottom", CubeListBuilder.create()
                        .texOffs(12, 52)
                        .addBox(-3.0F, 1.0F, 5.0F, 6.0F, 1.0F, 1.0F),
                PartPose.ZERO);
        emptyLens.addOrReplaceChild("bearing_left", CubeListBuilder.create()
                        .texOffs(26, 50)
                        .addBox(-3.0F, -3.0F, 5.0F, 1.0F, 4.0F, 1.0F),
                PartPose.ZERO);
        emptyLens.addOrReplaceChild("bearing_right", CubeListBuilder.create()
                        .texOffs(30, 50)
                        .addBox(2.0F, -3.0F, 5.0F, 1.0F, 4.0F, 1.0F),
                PartPose.ZERO);

        emptyLens.addOrReplaceChild("glass", CubeListBuilder.create()
                        .texOffs(36, 50)
                        .addBox(-3.0F, -4.0F, -5.5F, 6.0F, 6.0F, 0.0F),
                PartPose.rotation(0, Mth.PI, 0));

        partdefinition.addOrReplaceChild("base", CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-7.0F, 6.0F, -7.0F, 14.0F, 2.0F, 14.0F),
                PartPose.ZERO);

        pivot.addOrReplaceChild("lens", CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-3.0F, -4.0F, -6.0F, 6.0F, 6.0F, 1.0F, new CubeDeformation(0.01f)),
                PartPose.offsetAndRotation(0, 1, 0, 0, Mth.PI, 0));

        return LayerDefinition.create(meshdefinition, 64, 64);
    }
}
