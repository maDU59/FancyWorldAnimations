package fr.madu59.fwa.rendering.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;

public class InvisibleModelPart implements BlockStateModelPart {
    private final BlockStateModelPart part;
    private final Map<Direction, List<BakedQuad>> directions = new HashMap<Direction, List<BakedQuad>>();

    private static final Matrix4fc SHRINK_MATRIX = new Matrix4f()
            .translation(0.5f, 0.5f, 0.5f)
            .scale(0.0002f)
            .translate(-0.5f, -0.5f, -0.5f);

    public InvisibleModelPart(BlockStateModelPart originalPart) {
        this.part = originalPart;
    }

    @Override
    public List<BakedQuad> getQuads(Direction direction) {
        return this.directions.computeIfAbsent(direction, (k) -> scaleQuads(this.part.getQuads(k)));
    }

    @Override
    public boolean useAmbientOcclusion() {
        return false;
    }

    @Override
    public Material.Baked particleMaterial() {
        return this.part.particleMaterial();
    }

    @Override
    public int materialFlags() {
        return this.part.materialFlags();
    }

    private static List<BakedQuad> scaleQuads(List<BakedQuad> quads) {
        if (quads.isEmpty()) {
            return quads;
        } else {
            List<BakedQuad> scaledQuads = new ArrayList<BakedQuad>(quads.size());

            for(BakedQuad quad : quads) {
                scaledQuads.add(scaleQuad(quad));
            }

            return scaledQuads;
        }
    }

    private static Vector3fc scaleVertex(Vector3fc position) {
        return SHRINK_MATRIX.transformPosition(new Vector3f(position));
    }

    private static BakedQuad scaleQuad(BakedQuad quad) {
        return new BakedQuad(scaleVertex(quad.position0()), scaleVertex(quad.position1()), scaleVertex(quad.position2()), scaleVertex(quad.position3()), quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(), quad.direction(), quad.materialInfo());
    }
}
