package mekanism.common.content.gear.mekasuit;

import mekanism.api.annotations.ParametersAreNotNullByDefault;
import mekanism.api.gear.ICustomModule;
import mekanism.api.gear.IModule;
import mekanism.common.MekanismModules;
import mekanism.common.content.gear.ModuleHelper;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/**
 * Minecraft 1.12 has no Soul Speed enchantment, so this unit does what the enchantment does: soul sand stops slowing the wearer down, and walking on it is faster
 * than walking on other blocks.
 */
@ParametersAreNotNullByDefault
public class ModuleSoulSurferUnit implements ICustomModule<ModuleSoulSurferUnit> {

    private static final UUID SPEED_MODIFIER = UUID.fromString("5a6f7f0c-6d0e-4b57-9d5f-1f6b2f3a8c11");
    /**
     * What the motion of an entity is multiplied by for each block of soul sand it touches
     */
    private static final double SOUL_SAND_SLOWDOWN = 0.4;

    @Override
    public void tickClient(IModule<ModuleSoulSurferUnit> module, EntityPlayer player) {
        //Only the client moves its player
        if (player.isUser() && canSurf(player)) {
            int blocks = countSoulSand(player);
            if (blocks > 0) {
                double factor = Math.pow(1 / SOUL_SAND_SLOWDOWN, blocks);
                player.motionX *= factor;
                player.motionZ *= factor;
            }
        }
    }

    /**
     * Runs for every player so that the bonus goes away along with the boots.
     */
    public static void updateSpeed(EntityPlayer player) {
        IAttributeInstance speed = player.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
        AttributeModifier current = speed.getModifier(SPEED_MODIFIER);
        double bonus = 0;
        if (canSurf(player)) {
            ItemStack boots = player.getItemStackFromSlot(EntityEquipmentSlot.FEET);
            if (!boots.isEmpty()) {
                if (!player.onGround && current != null) {
                    //Keep the speed of the ground while jumping
                    return;
                }
                IModule<ModuleSoulSurferUnit> module = ModuleHelper.get().load(boots, MekanismModules.SOUL_SURFER_UNIT);
                if (module != null && module.isEnabled() && isOnSoulSand(player)) {
                    bonus = 0.03 * (1 + 0.35 * module.getInstalledCount());
                }
            }
        }
        if (current == null ? bonus != 0 : current.getAmount() != bonus) {
            if (current != null) {
                speed.removeModifier(current);
            }
            if (bonus != 0) {
                speed.applyModifier(new AttributeModifier(SPEED_MODIFIER, "Soul Surfer Unit", bonus, 0).setSaved(false));
            }
        }
    }

    private static boolean canSurf(EntityPlayer player) {
        return !player.capabilities.isFlying && !player.isElytraFlying() && !player.isRiding();
    }

    private static boolean isOnSoulSand(EntityPlayer player) {
        return player.world.getBlockState(new BlockPos(player.posX, player.getEntityBoundingBox().minY - 0.2, player.posZ)).getBlock() == Blocks.SOUL_SAND;
    }

    /**
     * Counts the same blocks as {@link net.minecraft.entity.Entity#doBlockCollisions()}
     */
    private static int countSoulSand(EntityPlayer player) {
        AxisAlignedBB box = player.getEntityBoundingBox();
        BlockPos min = new BlockPos(box.minX + 0.001, box.minY + 0.001, box.minZ + 0.001);
        BlockPos max = new BlockPos(box.maxX - 0.001, box.maxY - 0.001, box.maxZ - 0.001);
        int count = 0;
        for (BlockPos pos : BlockPos.getAllInBoxMutable(min, max)) {
            if (player.world.isBlockLoaded(pos) && player.world.getBlockState(pos).getBlock() == Blocks.SOUL_SAND) {
                count++;
            }
        }
        return count;
    }
}
