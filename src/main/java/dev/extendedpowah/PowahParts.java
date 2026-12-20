package dev.extendedpowah;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import owmii.powah.client.model.PowahLayerDefinitions;

final class PowahParts {
    static final String GLASS = "textures/block/energizing_orb_glass.png";
    private final ModelPart glass;
    private final ModelPart housing;

    PowahParts(BlockEntityRendererProvider.Context context) {
        glass = context.bakeLayer(PowahLayerDefinitions.ORB);
        housing = context.bakeLayer(PowahLayerDefinitions.REACTOR_PART);
    }

    record Part(Direction support, String housingTexture) {
        boolean isOrb() { return support != null; }
    }

    static Part select(MachineEntity machine) {
        var spec = machine.spec();
        if (spec == null) return null;
        return switch (spec.family()) {
            case "energizing_orb" -> new Part(machine.getBlockState().getValue(BlockStateProperties.FACING), null);
            case "reactor" -> new Part(null, "textures/model/tile/reactor_block_" + spec.stage().finish() + ".png");
            default -> null;
        };
    }

    ModelPart position(Part part, PoseStack poses) {
        poses.translate(0.5, 0.5, 0.5);
        if (part.isOrb()) {
            poses.mulPose(part.support().getOpposite().getRotation());
            poses.translate(0, 0.1, 0);
            poses.scale(1.8F, 1.8F, 1.8F);
            return glass;
        }
        poses.scale(1, -1, -1);
        return housing;
    }
}
