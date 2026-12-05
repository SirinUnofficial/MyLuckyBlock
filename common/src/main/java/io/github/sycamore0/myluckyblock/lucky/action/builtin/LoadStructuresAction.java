package io.github.sycamore0.myluckyblock.lucky.action.builtin;

import com.google.gson.JsonObject;
import io.github.sycamore0.myluckyblock.Constants;
import io.github.sycamore0.myluckyblock.lucky.action.ActionContext;
import io.github.sycamore0.myluckyblock.lucky.action.LuckyAction;
import io.github.sycamore0.myluckyblock.lucky.action.LuckyActions;
import io.github.sycamore0.myluckyblock.lucky.action.spec.LoadStructureSpec;
import io.github.sycamore0.myluckyblock.utils.helper.PosHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.Optional;

public final class LoadStructuresAction implements LuckyAction {
    @Override
    public void execute(ActionContext context, JsonObject step) {
        for (LoadStructureSpec structure : LuckyActions.spec(step, LoadStructureSpec.class)) {
            loadStructure(context.serverLevel(), PosHelper.parseVec3d(context.resolve(structure.getPos())), structure.getNamespace(), structure.getId());
        }
    }

    private static void loadStructure(ServerLevel serverLevel, BlockPos pos, String namespace, String structureName) {
        StructureTemplateManager manager = serverLevel.getStructureManager();
        ResourceLocation structureId = structureName.indexOf(':') >= 0 ? ResourceLocation.tryParse(structureName) : ResourceLocation.tryBuild(namespace, structureName);

        if (structureId == null) {
            Constants.LOG.error("Invalid structure id '{}' (namespace '{}'), skipping", structureName, namespace);
            return;
        }

        try {
            Optional<StructureTemplate> template = manager.get(structureId);

            if (template.isPresent()) {
                StructureTemplate structure = template.get();
                StructurePlaceSettings placement = new StructurePlaceSettings()
                        .setIgnoreEntities(false)
                        .setKnownShape(true)
                        .setRotation(Rotation.NONE)
                        .setMirror(Mirror.NONE);

                structure.placeInWorld(serverLevel, pos, pos, placement, serverLevel.getRandom(), 3);
            } else {
                Constants.LOG.error("Structure template {} is empty", structureId);
            }
        } catch (Exception e) {
            Constants.LOG.error("Failed to load structure {}", structureId, e);
        }
    }
}
